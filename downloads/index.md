---
title: Downloads
---

# Downloads <a class="krazo-preview-link" href="#preview" title="Try {{ site.data.preview.name }}"><i class="fa fa-flask"></i> Try the 4.1 preview</a> {#downloads}

{% include release-cards.html %}

## All releases

<table class="table table-striped">
  <thead>
    <tr>
      <th>Release</th>
      <th>Jakarta MVC</th>
      <th>Platform</th>
      <th>Released</th>
      <th>TCK results</th>
    </tr>
  </thead>
  <tbody>
    {% for release in site.data.releases %}
    {% assign certs = site.data.certifications | where: "krazo", release.version %}
    <tr>
      <td>
        <a href="{{ '/downloads/' | append: release.version | append: '.html' | relative_url }}">Eclipse Krazo {{ release.version }}</a>
        {% if forloop.first %}<span class="krazo-tag krazo-tag-latest">Latest</span>{% endif %}
        {% if release.security %}<span class="krazo-tag krazo-tag-security" title="Fixes {{ release.security }}"><i class="fa fa-shield"></i> Security</span>{% endif %}
      </td>
      <td>{{ release.mvc }}</td>
      <td>{{ release.platform }}</td>
      <td>{{ release.released }}</td>
      <td>
        {% if certs.size == 0 %}<span class="text-muted">&mdash;</span>{% endif %}
        {% for cert in certs %}<a href="{{ '/certifications/jakarta-mvc/' | append: cert.report | relative_url }}" title="{{ cert.runtime }}, {{ cert.java }}, TCK {{ cert.tck }}"><i class="fa fa-check"></i> {{ cert.label }}</a>{% unless forloop.last %}<br>{% endunless %}{% endfor %}
      </td>
    </tr>
    {% endfor %}
  </tbody>
</table>

The [compatibility page]({{ '/certifications/' | relative_url }}) lists all Jakarta MVC TCK results.

## <i class="fa fa-flask"></i> Preview: Eclipse Krazo 4.1.0-SNAPSHOT {#preview}

Eclipse Krazo 4.1.0 implements Jakarta MVC 3.1 for Jakarta EE 12. Snapshots are built from the `main` branch and
published to the Maven Central snapshot repository.

<div class="krazo-callout">
  <i class="fa fa-exclamation-triangle"></i> Snapshots are for trying out what's coming, not for production.
  Please report what you find in the <a href="https://github.com/eclipse-ee4j/krazo/issues">issue tracker</a>.
</div>

### 1. Add the snapshot repository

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

### 2. Pick your runtime

The dependencies depend on your runtime. These are the runtimes the Jakarta MVC TCK runs on for 4.1.0:

| Runtime | Tested with | Krazo module | Jakarta MVC TCK |
|---|---|---|---|
| [Eclipse GlassFish](#eclipse-glassfish) | 9.0.0-M4 | `krazo-jersey` | <span class="krazo-tck-pass"><i class="fa fa-check"></i> 167/167</span> |
| [WildFly](#wildfly) | WildFly Preview 42.0.0.Final | `krazo-resteasy` | <span class="krazo-tck-pass"><i class="fa fa-check"></i> 167/167</span> |
| [Open Liberty](#open-liberty) | 26.0.0.12-beta | `krazo-resteasy` | <span class="krazo-tck-partial"><i class="fa fa-exclamation-circle"></i> 159/167</span> |
| [Apache Tomcat](#apache-tomcat) <span class="krazo-tag krazo-tag-new">New</span> | 12.0.0-M1 snapshots | `krazo-tomcat` | <span class="krazo-tck-pass"><i class="fa fa-check"></i> 167/167</span> |
| [Eclipse Jetty](#eclipse-jetty) <span class="krazo-tag krazo-tag-new">New</span> | 12.1.16, ee11 environment | `krazo-jetty` | <span class="krazo-tck-pass"><i class="fa fa-check"></i> 167/167</span> |
{: .table .table-striped}

#### Eclipse GlassFish {#eclipse-glassfish}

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

#### WildFly {#wildfly}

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

#### Open Liberty {#open-liberty}

Tested with Open Liberty 26.0.0.12-beta and the features `restfulWS`, `cdi`, `servlet`, `validation` and `pages`.
Use the same dependencies as for WildFly.

Open Liberty doesn't let Krazo stop RESTEasy from validating controller parameters itself. The
[documentation](../documentation/latest/index.html#_wildfly_jboss_eap_and_openliberty_21_x) describes how to let Krazo
handle validation on Open Liberty.

Open Liberty 26.0.0.12-beta ends an expression in a JSP at the first `}`, so expressions with a map literal, such as
`${mvc.uri('name', {'id': 1})}`, fail. Eight tests of the Jakarta MVC TCK fail because of this.

#### Apache Tomcat <span class="krazo-tag krazo-tag-new">New</span> {#apache-tomcat}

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

#### Eclipse Jetty <span class="krazo-tag krazo-tag-new">New</span> {#eclipse-jetty}

Tested with Jetty 12.1.16. Jetty has no Jakarta EE 12 environment yet, so Krazo runs in the `ee11` environment of
Jetty 12.1, and `krazo-jetty` brings the Jakarta EE 11 versions of the libraries. Jetty provides neither Jakarta REST
nor CDI. `krazo-jetty` brings them with Jakarta MVC and Krazo: Eclipse Jersey, Weld, Hibernate Validator and JSTL.

```
<dependency>
  <groupId>org.eclipse.krazo</groupId>
  <artifactId>krazo-jetty</artifactId>
  <version>4.1.0-SNAPSHOT</version>
</dependency>
```

Enable the Jetty modules `ee11-deploy`, `ee11-annotations`, `ee11-apache-jsp` and `ee11-cdi`, and add a `beans.xml`
to `WEB-INF`. The
[Eclipse Jetty chapter](https://github.com/eclipse-ee4j/krazo/blob/main/documentation/src/main/asciidoc/_jetty.adoc)
of the documentation for 4.1.0 describes the setup.

<a class="krazo-back-to-top" href="#downloads"><i class="fa fa-arrow-up"></i> Back to top</a>
