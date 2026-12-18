# Downloads
[Eclipse Krazo 4.0.5](4.0.5.md)

[Eclipse Krazo 4.0.4](4.0.4.md)

[Eclipse Krazo 4.0.2](4.0.2.md)

[Eclipse Krazo 4.0.0](4.0.0.md)

[Eclipse Krazo 3.0.1](3.0.1.md)

[Eclipse Krazo 3.0.0](3.0.0.md)

[Eclipse Krazo 2.0.1](2.0.1.md)

[Eclipse Krazo 2.0.0](2.0.0.md)

[Eclipse Krazo 1.1.0](1.1.0.md)

## Preview: Eclipse Krazo 4.1.0-SNAPSHOT

Eclipse Krazo 4.1.0 implements Jakarta MVC 3.1 for Jakarta EE 12. Snapshots are built from the `main` branch and
published to the Maven Central snapshot repository. They are meant for trying out what's coming, not for production.
Please report what you find in the [issue tracker](https://github.com/eclipse-ee4j/krazo/issues).

Krazo 4.1.0 requires Java 21 or later. Add the snapshot repository to your `pom.xml`:

```
<repositories>
  <repository>
    <id>central-portal-snapshots</id>
    <url>https://central.sonatype.com/repository/maven-snapshots/</url>
    <releases>
      <enabled>false</enabled>
    </releases>
    <snapshots>
      <enabled>true</enabled>
    </snapshots>
  </repository>
</repositories>
```

The dependencies depend on your runtime. The runtimes below are the ones the Jakarta MVC TCK runs on for 4.1.0.

### Eclipse GlassFish

Tested with GlassFish 9.0.0-M4.

```
<dependency>
  <groupId>jakarta.mvc</groupId>
  <artifactId>jakarta.mvc-api</artifactId>
  <version>3.1.0-SNAPSHOT</version>
</dependency>

<dependency>
  <groupId>org.eclipse.krazo</groupId>
  <artifactId>krazo-jersey</artifactId>
  <version>4.1.0-SNAPSHOT</version>
</dependency>
```

GlassFish includes Jakarta MVC and Krazo 4.0.2 in `glassfish/modules`, which take precedence over the ones in your
application. Remove `glassfish/modules/jakarta.mvc-api.jar` and `glassfish/modules/krazo-*.jar` and restart the server
before deploying.

### WildFly

Tested with WildFly Preview 42.0.0.Final.

```
<dependency>
  <groupId>jakarta.mvc</groupId>
  <artifactId>jakarta.mvc-api</artifactId>
  <version>3.1.0-SNAPSHOT</version>
</dependency>

<dependency>
  <groupId>org.eclipse.krazo</groupId>
  <artifactId>krazo-resteasy</artifactId>
  <version>4.1.0-SNAPSHOT</version>
</dependency>
```

### Open Liberty

Tested with Open Liberty 26.0.0.11 and the features `restfulWS`, `cdi`, `servlet`, `validation` and `pages`.
Use the same dependencies as for WildFly.

Open Liberty doesn't let Krazo stop RESTEasy from validating controller parameters itself. The
[documentation](../documentation/latest/index.html#_wildfly_jboss_eap_and_openliberty_21_x) describes how to let Krazo
handle validation on Open Liberty.

Open Liberty 26.0.0.11 ends an expression in a JSP at the first `}`, so expressions with a map literal, such as
`${mvc.uri('name', {'id': 1})}`, fail. Eight tests of the Jakarta MVC TCK fail because of this.

### Apache Tomcat

Tested with the Tomcat 12.0.0-M1 nightly snapshots from the
[Apache snapshot repository](https://repository.apache.org/content/groups/snapshots/org/apache/tomcat/tomcat/12.0.0-M1-SNAPSHOT/).
Tomcat provides neither Jakarta REST nor CDI. `krazo-tomcat` brings them with Jakarta MVC and Krazo: Eclipse Jersey,
Weld, Hibernate Validator and JSTL.

```
<dependency>
  <groupId>org.eclipse.krazo</groupId>
  <artifactId>krazo-tomcat</artifactId>
  <version>4.1.0-SNAPSHOT</version>
</dependency>
```

Add a `beans.xml` to `WEB-INF`. The
[Apache Tomcat chapter](https://github.com/eclipse-ee4j/krazo/blob/main/documentation/src/main/asciidoc/_tomcat.adoc)
of the documentation for 4.1.0 describes the setup.
