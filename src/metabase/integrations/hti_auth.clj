(ns metabase.integrations.hti-auth
  (:require [clojure.string :as str]
            [clojure.tools.logging :as log]
            [metabase.api.common :as api]
            [metabase.config :as config]
            [metabase.models.permissions-group :as perms-group]
            [metabase.models.user :as user :refer [User]]
            [metabase.plugins.classloader :as classloader]
            [metabase.util :as u]
            [metabase.util.i18n :refer [deferred-tru trs tru]]
            [ring.util.codec :as codec]
            [schema.core :as s]
            [toucan.db :as db])
  (:import (com.hti.auth.server2 HtiAuth)))

;; Load EE implementation if available
(u/ignore-exceptions (classloader/require 'metabase-enterprise.enhancements.integrations.google))

(def ^:private non-existant-account-message
  (deferred-tru "You'll need an administrator to create a Metabase account before you can use HTI to log in."))

;;; ------------------------------------------------ Environment -------------------------------------------------
;; HtiAuth picks its Google Identity Platform project from the `env` system property:
;; prod -> nebulaone, qa -> nebulaone-qa, anything else -> nebulaone-ci.
;; If `-Denv` isn't passed, derive it from Metabase's run mode, so the released jar (prod mode) uses nebulaone and
;; `clojure -M:run` / `-A:dev` (dev mode) use nebulaone-ci. This must run before the first `HtiAuth/getInstance`.

(defn hti-env
  "The HTI environment: the `env` system property, defaulting to \"prod\" in prod run mode and \"dev\" otherwise."
  ^String []
  (or (System/getProperty "env")
      (if config/is-prod? "prod" "dev")))

(when-not (System/getProperty "env")
  (System/setProperty "env" (hti-env)))

(defn- expected-audience
  "The Firebase project id that tokens must be issued for (the token's `aud`)."
  []
  (case (hti-env)
    "prod" "nebulaone"
    "qa"   "nebulaone-qa"
    "nebulaone-ci"))

(log/info (trs "HTI Auth environment: {0} (project {1})" (hti-env) (expected-audience)))

(defn- login-base-url []
  (case (hti-env)
    "prod" "https://login.hti.app"
    "qa"   "https://login-qa.hti.app"
    "https://login-ci.hti.app"))

(defn hti-login-url
  "URL of the hosted HTI login page for this environment. After sign-in it redirects the browser to
  `<base-url>/api/session/hti_auth_session?idToken=...&signInSuccessUrl=<base-url>/`. Pass `logout? true` to sign the
  user out of the hosted page as well."
  [base-url logout?]
  (str (login-base-url)
       "?app=" (codec/url-encode (or (config/config-str :mb-hti-auth-app) "nebulaask"))
       "&authSessionUrl=" (codec/url-encode (str base-url "/api/session/hti_auth_session"))
       "&signInSuccessUrl=" (codec/url-encode (str base-url "/"))
       (when logout? "&logout=true")))

;;; ------------------------------------------------ Token checks ------------------------------------------------

(defn- verify-hti-auth-token-claims
  [token-claims]
  (when-not (= (get token-claims "aud") (expected-audience))
    (throw (ex-info (str (tru "HTI Sign-In token appears to be incorrect.") " "
                         (tru "Double check that it comes from HTI (aud must equal `{0}`)." (expected-audience)))
                    {:status-code 400})))
  (when (str/blank? (get token-claims "email"))
    (throw (ex-info (tru "HTI Sign-In token has no email.") {:status-code 400})))
  ;; only the boolean `true` counts as verified; a missing claim or the string "true" is rejected
  (when-not (true? (get token-claims "email_verified"))
    (throw (ex-info (tru "Email is not verified.") {:status-code 400})))
  {:name (get token-claims "name")
   :email (get token-claims "email")})

(defn- autocreate-user-allowed-for-email? [email]
  (boolean
   (let [domains "hti-systems.co.za"]
     (some
      (partial u/email-in-domain? email)
      (str/split domains #"\s*,\s*")))))

(defn- check-autocreate-user-allowed-for-email
  "Throws if an admin needs to intervene in the account creation."
  [email]
  (when-not (autocreate-user-allowed-for-email? email)
    (throw
     (ex-info (str non-existant-account-message)
              {:status-code 401
               :errors  {:_error non-existant-account-message}}))))

(s/defn ^:private hti-auth-create-new-user!
  [{:keys [email] :as new-user} :- user/NewUser]
  (check-autocreate-user-allowed-for-email email)
  ;; this will just give the user a random password; they can go reset it if they ever change their mind and want to
  ;; log in without HTI Auth; this lets us keep the NOT NULL constraints on password / salt without having to make
  ;; things hairy and only enforce those for non-Google Auth users
   (let [created-user (user/create-new-google-auth-user! new-user)]
     (user/set-permissions-groups! created-user #{(perms-group/all-users) (perms-group/admin)})
     created-user))

(s/defn ^:private hti-auth-fetch-or-create-user! :- metabase.models.user.UserInstance
  [first-name last-name email]
  (log/info "First Name" first-name)
  (log/info "First Name" last-name)
  (or (db/select-one [User :id :email :last_login] :%lower.email (u/lower-case-en email))
      (hti-auth-create-new-user! {:first_name first-name
                                  :last_name  last-name
                                  :email      email})))

(defn do-hti-auth
  "Verify an HTI Sign-In ID `token` with HtiAuth and return the matching user, creating one if allowed."
  [^String token]
  (let [token-claims         (.verifyIdToken (HtiAuth/getInstance) token)
        {:keys [name email]} (verify-hti-auth-token-claims token-claims)
        [first-name last-name] (str/split (str/trim (or name email)) #"\s+" 2)]
    (log/info (trs "Successfully authenticated HTI Sign-In token for: {0}" email))
    (api/check-500 (hti-auth-fetch-or-create-user! first-name (or last-name "") email))))
