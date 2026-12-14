# Metabase

[Metabase](https://www.metabase.com/) is the easy, open-source way for everyone in your company to ask questions and learn from data.

![Metabase Product Screenshot](docs/images/metabase-product-screenshot.svg)

[![Latest Release](https://img.shields.io/github/release/metabase/metabase.svg?label=latest%20release)](https://github.com/metabase/metabase/releases)
[![Circle CI](https://circleci.com/gh/metabase/metabase.svg?style=svg&circle-token=3ccf0aa841028af027f2ac9e8df17ce603e90ef9)](https://circleci.com/gh/metabase/metabase)
[![codecov](https://codecov.io/gh/metabase/metabase/branch/master/graph/badge.svg)](https://codecov.io/gh/metabase/metabase)
![Docker Pulls](https://img.shields.io/docker/pulls/metabase/metabase)

## Features

- [Set up in five minutes](https://www.metabase.com/docs/latest/setting-up-metabase.html) (we're not kidding).
- Let anyone on your team [ask questions](https://www.metabase.com/docs/latest/users-guide/04-asking-questions.html) without knowing SQL.
- Use the [SQL editor](https://www.metabase.com/docs/latest/users-guide/writing-sql.html) for more complex queries.
- Build handsome, interactive [dashboards](https://www.metabase.com/docs/latest/users-guide/07-dashboards.html) with filters, auto-refresh, fullscreen, and custom click behavior.
- Create [models](https://www.metabase.com/learn/getting-started/models) that clean up, annotate, and/or combine raw tables.
- Define canonical [segments and metrics](https://www.metabase.com/docs/latest/administration-guide/07-segments-and-metrics.html) for your team to use.
- Send data to Slack or email on a schedule with [dashboard subscriptions](https://www.metabase.com/docs/latest/users-guide/dashboard-subscriptions).
- Set up [alerts](https://www.metabase.com/docs/latest/users-guide/15-alerts.html) to have Metabase notify you when your data changes.
- [Embed charts and dashboards](https://www.metabase.com/docs/latest/administration-guide/13-embedding.html) in your app, or even [your entire Metabase](https://www.metabase.com/docs/latest/enterprise-guide/full-app-embedding.html).

Take a [tour of Metabase](https://www.metabase.com/learn/getting-started/tour-of-metabase).

## Supported databases

- [Officially supported databases](https://www.metabase.com/docs/latest/administration-guide/01-managing-databases.html#officially-supported-databases).
- [Community-supported drivers](https://www.metabase.com/docs/latest/developers-guide/partner-and-community-drivers.html#how-to-use-a-community-built-driver).

## Installation

Metabase can be run just about anywhere. Check out our [Installation Guides](https://www.metabase.com/docs/latest/operations-guide/installing-metabase.html).

### HTI private dependencies

`com.hti/hti-auth-server-2` comes from Google Artifact Registry
(`europe-west1-maven.pkg.dev/hti-build/hti-maven`, repo id `artifact-registry` in `deps.edn`).
The Maven settings with the `artifact-registry` credentials are stored in Google Secret Manager as
`maven-settings`. Download them to `~/.m2/settings.xml` (this overwrites any existing file, so back
it up or merge by hand if you already have one):

```bash
gcloud secrets versions access latest --secret=maven-settings --project=1006690200145 > ~/.m2/settings.xml
clojure -M:run
```

### HTI Auth environments

Sign-in goes through the hosted HTI login page. The server picks the Google Identity Platform project from the
`env` system property, which defaults from Metabase's run mode:

| How it runs | `env` | Project | Login page |
| --- | --- | --- | --- |
| `clojure -M:run`, `-A:dev`, tests (dev/test run mode) | `dev` | `nebulaone-ci` | `login-ci.hti.app` |
| Released jar (prod run mode) | `prod` | `nebulaone` | `login.hti.app` |

Pass `-Denv=prod|qa|dev` to override it. The `app` id sent to the login page defaults to `nebulaask`
(override with `MB_HTI_AUTH_APP`).

### Running the backend tests

Pulse and email rendering use the static visualization bundle, so build it once before running the backend tests
(and again after frontend changes to static viz):

```bash
yarn build-static-viz
clojure -X:dev:test
```

Without it, `metabase.pulse.render.body-test` fails with `Javascript resource not found:
frontend_client/app/dist/lib-static-viz.bundle.js`, and the pulse/alert email tests come up one image short (the
email icon is rendered with the same bundle).

Tests that check email text use `(public-settings/application-name)` rather than a hard-coded "Metabase", because
this fork defaults the application name to AskNebula.

## Contributing

To get started with a development installation of the Metabase, check out our [Developers Guide](https://www.metabase.com/docs/latest/developers-guide/start).

## Internationalization

We want Metabase to be available in as many languages as possible. See which translations are available and help contribute to internationalization using our project over at [POEditor](https://poeditor.com/join/project/ynjQmwSsGh). You can also check out our [policies on translations](https://www.metabase.com/docs/latest/administration-guide/localization.html).

## Extending Metabase

Metabase also allows you to hit our Query API directly from Javascript to integrate the simple analytics we provide with your own application or third party services to do things like:

- Build moderation interfaces.
- Export subsets of your users to third party marketing automation software.
- Provide a specialized customer lookup application for the people in your company.

Check out our guide, [Working with the Metabase API](https://www.metabase.com/learn/administration/metabase-api).

## Security Disclosure

See [SECURITY.md](./SECURITY.md) for details.

## License

This repository contains the source code for both the Open Source edition of Metabase, released under the AGPL, as well as the [commercial editions of Metabase](https://www.metabase.com/pricing/), which are released under the Metabase Commercial Software License.

See [LICENSE.txt](./LICENSE.txt) for details.

Unless otherwise noted, all files © 2022 Metabase, Inc.
