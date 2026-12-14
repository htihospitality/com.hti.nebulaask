(ns metabase.integrations.hti-auth-test
  (:require [clojure.string :as str]
            [clojure.test :refer :all]
            [metabase.integrations.hti-auth :as hti-auth]))

(def ^:private verify-claims #'hti-auth/verify-hti-auth-token-claims)

(defn- valid-claims []
  {"aud"            (#'hti-auth/expected-audience)
   "name"           "Test User"
   "email"          "test.user@hti-systems.co.za"
   "email_verified" true})

(defn- rejection [claims]
  (try
    (verify-claims claims)
    nil
    (catch clojure.lang.ExceptionInfo e
      {:message (ex-message e) :status-code (:status-code (ex-data e))})))

(defn- with-env [env thunk]
  (let [original (System/getProperty "env")]
    (try
      (System/setProperty "env" env)
      (thunk)
      (finally
        (if original
          (System/setProperty "env" original)
          (System/clearProperty "env"))))))

(deftest environment-test
  (testing "without -Denv, a non-prod run mode (tests, `clojure -M:run`) defaults to dev, i.e. nebulaone-ci"
    (let [original (System/getProperty "env")]
      (try
        (System/clearProperty "env")
        (is (= "dev" (hti-auth/hti-env)))
        (finally
          (when original (System/setProperty "env" original))))))
  (testing "-Denv wins over the run mode"
    (with-env "prod" #(is (= "prod" (hti-auth/hti-env)))))
  (testing "env -> expected token audience (Firebase project)"
    (doseq [[env project] {"prod" "nebulaone", "qa" "nebulaone-qa", "dev" "nebulaone-ci", "ci" "nebulaone-ci"}]
      (with-env env #(is (= project (#'hti-auth/expected-audience)) env)))))

(deftest hti-login-url-test
  (testing "points at the hosted login page for the environment"
    (doseq [[env host] {"prod" "https://login.hti.app?", "qa" "https://login-qa.hti.app?", "dev" "https://login-ci.hti.app?"}]
      (with-env env #(is (str/starts-with? (hti-auth/hti-login-url "http://localhost:3000" false) host) env))))
  (testing "passes the app id and callback URLs, URL-encoded"
    (with-env "dev"
      #(let [url (hti-auth/hti-login-url "http://localhost:3000" false)]
         (is (str/includes? url "app=nebulaask"))
         (is (str/includes? url "authSessionUrl=http%3A%2F%2Flocalhost%3A3000%2Fapi%2Fsession%2Fhti_auth_session"))
         (is (str/includes? url "signInSuccessUrl=http%3A%2F%2Flocalhost%3A3000%2F"))
         (is (not (str/includes? url "logout")))))
    (with-env "dev"
      #(is (str/ends-with? (hti-auth/hti-login-url "http://localhost:3000" true) "&logout=true")))))

(deftest verify-hti-auth-token-claims-test
  (testing "verified email returns name and email"
    (is (= {:name "Test User" :email "test.user@hti-systems.co.za"}
           (verify-claims (valid-claims)))))

  (testing "unverified email is rejected"
    (doseq [[desc claims] {"false"           (assoc (valid-claims) "email_verified" false)
                           "missing"         (dissoc (valid-claims) "email_verified")
                           "string \"true\"" (assoc (valid-claims) "email_verified" "true")}]
      (testing desc
        (is (= {:message "Email is not verified." :status-code 400}
               (rejection claims))))))

  (testing "missing or blank email is rejected"
    (doseq [claims [(dissoc (valid-claims) "email") (assoc (valid-claims) "email" " ")]]
      (is (= 400 (:status-code (rejection claims))))))

  (testing "token from another environment's project is rejected"
    (with-env "dev"
      #(is (= 400 (:status-code (rejection (assoc (valid-claims) "aud" "nebulaone"))))))
    (with-env "prod"
      #(is (= 400 (:status-code (rejection (assoc (valid-claims) "aud" "nebulaone-ci"))))))))
