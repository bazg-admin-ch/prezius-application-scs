# prezius-application-scs

Prezius Application manages applications for precious-metal marks and licences at the Swiss Federal Office for Customs and Border Security (FOCBS). It connects business-partner submissions with staff review and registration workflows.

## Features

- Prepare and submit draft applications.
- Review submissions, request revisions and approve applications.
- Display application progress, available actions and mark images.

## Build and usage

Use Java 25, Maven and Node.js 22 with npm. Run `mvn verify` from the repository root to build and test the Maven modules. The Angular application is in `prezius-application-scs-ui`; its `package.json` provides build, test and development-server commands.

Builds require access to the configured artifact repositories. Running the backend also requires environment-specific database, messaging, authentication and service-integration configuration. Start the executable JAR built by `prezius-application-scs-web` with that configuration; the published source does not include a complete deployment environment.

## Contributions

This repository is published for transparency. We do not accept contributions from the public. See [CONTRIBUTING.md](CONTRIBUTING.md) for details.

## License

Licensed under the [Apache License 2.0](LICENSE).
See [third-party licenses](THIRD-PARTY-LICENSES.md) for dependency notices.
