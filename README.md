![Jenkins](https://img.shields.io/jenkins/build?jobUrl=https://ci.eclipse.org/krazo/job/master-build-only/)

# Eclipse Krazo

Eclipse Krazo is an implementation of action-based MVC specified by Jakarta MVC 2.0. It builds on top of Jakarta RESTful Webservices 
and currently contains support for RESTEasy and Jersey with a well-defined SPI for other implementations.

On Apache Tomcat, which provides neither Jakarta REST nor CDI, the `krazo-tomcat` dependency brings Krazo with Jersey,
Weld, Hibernate Validator and JSTL. See the Apache Tomcat chapter of the [documentation](documentation/src/main/asciidoc/_tomcat.adoc).
On Eclipse Jetty 12.1, the `krazo-jetty` dependency does the same with the Jakarta EE 11 versions of these libraries.
See the Eclipse Jetty chapter of the [documentation](documentation/src/main/asciidoc/_jetty.adoc).

## Running the testsuite

Eclipse Krazo has configurations to run the testsuite against a bunch of application servers like WildFly, Payara, Glassfish or Liberty,
and against Apache Tomcat and Eclipse Jetty.
The following sections describe how you test Eclipse Krazo against them. At the moment, we test against following servers:

- Glassfish 8.x.x
- WildFly 27.x.x
- OpenLiberty 26.x, including beta releases
- Apache Tomcat 12 (snapshots, with `krazo-tomcat`)
- Eclipse Jetty 12.1, ee11 environment (embedded, with `krazo-jetty`)

### Preconditions
- JDK 17
- SNAPSHOTs are up to date in your local repository

### Glassfish
To run the Krazo testsuite with Eclipse Glassfish, you need to follow these steps:

1. Download Eclipse Glassfish from the [official download page](https://glassfish.org/download) and unzip it.
2. Start Eclipse Glassfish via `glassfish6/glassfish/bin/startserv`
3. Go into the `testsuite` package of Eclipse Krazo and execute `mvn clean integration-test -Ptestsuite-glassfish`

### WildFly
To run the Krazo testsuite with WildFly, you need to run `testsuite-wildfly-managed` or follow these steps:

1. Download WildFly from the WildFly [download page](https://wildfly.org/downloads/) and unzip it somewhere you'll find it again.
2. Start WildFly with `sh standalone.sh --debug`. This enables you to remote-debug the Arquillian tests.
3. Go into the `testsuite` package of Eclipse Krazo and execute `mvn clean integration-test -Ptestsuite-wildfly`

### OpenLiberty
To run the Krazo testsuite with OpenLiberty, you just need to run `mvn verify -P testsuite-liberty-managed`. Maven
will download and configure an instance of OpenLiberty for you. The version is set by the `liberty.version` property.
Beta releases are published under their own group id, so set `liberty.groupId` as well to test one, for example
`mvn verify -P testsuite-liberty-managed -Dliberty.version=26.0.0.12-beta -Dliberty.groupId=io.openliberty.beta`.
The same properties apply to the TCK with `-Dtck-env=liberty`.

### Apache Tomcat
To run the Krazo testsuite with Apache Tomcat, run `mvn verify -P testsuite-tomcat-managed` in the `testsuite` package.
Maven will download Tomcat, add a user for the Tomcat manager and deploy the tests with `krazo-tomcat`. The Tomcat version
is set by the `tomcat.version` property. Tomcat 12 is only available as nightly snapshots so far, which Maven downloads
from the Apache snapshot repository. Install the Krazo modules first, for example with `mvn install -DskipTests` in the
root directory, so the testsuite uses the current `krazo-tomcat`.

To run the TCK on Apache Tomcat, run `mvn -pl tck -DversionUpdateCheckSkip -Ddash.skip -Dtck-env=tomcat verify` in the root directory.

### Eclipse Jetty
To run the Krazo testsuite with Eclipse Jetty, run `mvn verify -P testsuite-jetty-embedded` in the `testsuite` package.
Jetty runs embedded in the test JVM, in its ee11 environment, and the tests are deployed with `krazo-jetty`. The Jetty
version is set by the `jetty.version` property. As for Tomcat, install the Krazo modules first, so the testsuite uses the
current `krazo-jetty`.

To run the TCK on Eclipse Jetty, run `mvn -pl tck -DversionUpdateCheckSkip -Ddash.skip -Dtck-env=jetty verify` in the root directory.

### Troubleshooting

#### Tests are failing locally but not in Jenkins
In this case, ensure that your local SNAPSHOTS are the newest version of Krazo. Most of time, this solves the problem.

### Developer resources

### license-tool-plugin for checking dependencies

To check if a dependency requires a CQ, the command `mvn org.eclipse.dash:license-tool-plugin:license-check -Dskip.dash=false` can be executed. This creates a summary file in `target/dash/summary`.
