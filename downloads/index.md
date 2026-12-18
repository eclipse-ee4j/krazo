<style>
  .krazo-preview-link {
    display: inline-block;
    margin-left: .4em;
    padding: .3em .8em;
    border-radius: 2em;
    background: linear-gradient(135deg, #f7941e, #e5531a);
    color: #fff !important;
    font-size: .45em;
    font-weight: 500;
    letter-spacing: .03em;
    text-transform: uppercase;
    vertical-align: middle;
    box-shadow: 0 2px 6px rgba(229, 83, 26, .35);
    transition: transform .15s ease, box-shadow .15s ease;
  }
  .krazo-preview-link:hover,
  .krazo-preview-link:focus {
    text-decoration: none;
    transform: translateY(-1px);
    box-shadow: 0 4px 12px rgba(229, 83, 26, .45);
  }
  .krazo-cards {
    display: flex;
    flex-wrap: wrap;
    gap: 20px;
    margin: 20px 0 30px;
  }
  .krazo-card {
    flex: 1 1 280px;
    padding: 22px 24px;
    border-radius: 8px;
  }
  .krazo-card h2 {
    margin: 10px 0 6px;
    font-size: 26px;
  }
  .krazo-card p {
    margin-bottom: 14px;
  }
  .krazo-card .btn {
    margin: 0 6px 6px 0;
  }
  .krazo-card-release {
    border: 1px solid #dcdcdc;
    border-top: 4px solid #3c8d40;
    background: #fff;
  }
  .krazo-card-preview {
    background: linear-gradient(135deg, #2c2255 0%, #4a2c7a 55%, #7a3b8f 100%);
    color: #f2eefa;
  }
  .krazo-card-preview h2 {
    color: #fff;
  }
  .krazo-card-preview code {
    background: rgba(255, 255, 255, .14);
    color: #fff;
    white-space: nowrap;
  }
  .krazo-card-preview .btn-krazo {
    background: #f7941e;
    border-color: #f7941e;
    color: #fff;
  }
  .krazo-card-preview .btn-krazo:hover,
  .krazo-card-preview .btn-krazo:focus {
    background: #e5531a;
    border-color: #e5531a;
    color: #fff;
  }
  .krazo-tag {
    display: inline-block;
    padding: .25em .7em;
    border-radius: 2em;
    font-size: 12px;
    font-weight: 500;
    letter-spacing: .03em;
    text-transform: uppercase;
  }
  .krazo-tag-latest { background: #e3f1e4; color: #2c6b2f; }
  .krazo-tag-security { background: #fbe3e1; color: #a12a1f; }
  .krazo-tag-preview { background: rgba(255, 255, 255, .16); color: #fff; }
  .krazo-tag-new { background: #f7941e; color: #fff; vertical-align: middle; margin-left: .4em; }
  .krazo-tck-pass { color: #2c6b2f; font-weight: 500; }
  .krazo-tck-partial { color: #9a5b00; font-weight: 500; }
  .krazo-callout {
    margin: 20px 0;
    padding: 14px 18px;
    border-left: 4px solid #f7941e;
    background: #fff7ec;
    border-radius: 4px;
  }
  .krazo-back-to-top {
    font-size: 13px;
  }
  @media (max-width: 767px) {
    main table.table {
      display: block;
      overflow-x: auto;
    }
  }
</style>

# Downloads <a class="krazo-preview-link" href="#preview" title="Try Eclipse Krazo 4.1.0-SNAPSHOT"><i class="fa fa-flask"></i> Try the 4.1 preview</a> {#downloads}

<div class="krazo-cards">
  <div class="krazo-card krazo-card-release">
    <span class="krazo-tag krazo-tag-latest"><i class="fa fa-check-circle"></i> Latest release</span>
    <span class="krazo-tag krazo-tag-security"><i class="fa fa-shield"></i> Security fix</span>
    <h2>Eclipse Krazo 4.0.5</h2>
    <p>Jakarta MVC 3.0 on Jakarta EE 11. Fixes
      <a href="https://www.cve.org/CVERecord?id=CVE-2026-154220">CVE-2026-154220</a>: all users should upgrade.</p>
    <a class="btn btn-primary" href="4.0.5.html"><i class="fa fa-download"></i> Get 4.0.5</a>
    <a class="btn btn-default" href="https://github.com/eclipse-ee4j/krazo/releases/tag/4.0.5"><i class="fa fa-github"></i> Release notes</a>
    <a class="btn btn-default" href="../documentation/latest/index.html"><i class="fa fa-book"></i> User guide</a>
  </div>
  <div class="krazo-card krazo-card-preview">
    <span class="krazo-tag krazo-tag-preview"><i class="fa fa-flask"></i> Preview</span>
    <h2>Eclipse Krazo 4.1</h2>
    <p>Jakarta MVC 3.1 on Jakarta EE 12, and Krazo now runs on Apache Tomcat 12 with <code>krazo-tomcat</code>.
      Try <code>4.1.0-SNAPSHOT</code> on GlassFish, WildFly, Open Liberty or Tomcat.</p>
    <a class="btn btn-krazo" href="#preview"><i class="fa fa-rocket"></i> Try the preview</a>
  </div>
</div>

## All releases

| Release | Jakarta MVC | Platform | Released |
|---|---|---|---|
| [Eclipse Krazo 4.0.5](4.0.5.md) <span class="krazo-tag krazo-tag-latest">Latest</span> | 3.0 | Jakarta EE 11 | December 2026 |
| [Eclipse Krazo 4.0.4](4.0.4.md) | 3.0 | Jakarta EE 11 | November 2026 |
| [Eclipse Krazo 4.0.2](4.0.2.md) | 3.0 | Jakarta EE 11 | June 2026 |
| [Eclipse Krazo 4.0.0](4.0.0.md) | 3.0 | Jakarta EE 11 | April 2025 |
| [Eclipse Krazo 3.0.1](3.0.1.md) | 2.1 | Jakarta EE 10 | October 2022 |
| [Eclipse Krazo 3.0.0](3.0.0.md) | 2.1 | Jakarta EE 10 | September 2022 |
| [Eclipse Krazo 2.0.1](2.0.1.md) | 2.0 | Jakarta EE 9 | May 2021 |
| [Eclipse Krazo 2.0.0](2.0.0.md) | 2.0 | Jakarta EE 9 | November 2020 |
| [Eclipse Krazo 1.1.0](1.1.0.md) | 1.1 | Jakarta EE 8 | October 2020 |
{: .table .table-striped}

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
| [Open Liberty](#open-liberty) | 26.0.0.11 | `krazo-resteasy` | <span class="krazo-tck-partial"><i class="fa fa-exclamation-circle"></i> 159/167</span> |
| [Apache Tomcat](#apache-tomcat) <span class="krazo-tag krazo-tag-new">New</span> | 12.0.0-M1 snapshots | `krazo-tomcat` | <span class="krazo-tck-pass"><i class="fa fa-check"></i> 167/167</span> |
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

Tested with Open Liberty 26.0.0.11 and the features `restfulWS`, `cdi`, `servlet`, `validation` and `pages`.
Use the same dependencies as for WildFly.

Open Liberty doesn't let Krazo stop RESTEasy from validating controller parameters itself. The
[documentation](../documentation/latest/index.html#_wildfly_jboss_eap_and_openliberty_21_x) describes how to let Krazo
handle validation on Open Liberty.

Open Liberty 26.0.0.11 ends an expression in a JSP at the first `}`, so expressions with a map literal, such as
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

<a class="krazo-back-to-top" href="#downloads"><i class="fa fa-arrow-up"></i> Back to top</a>
