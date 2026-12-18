---
title: Eclipse Krazo
hero: true
---

{% include release-cards.html %}

<section class="krazo-section">
<div class="krazo-split">
<div markdown="1">

## Action-based MVC for Jakarta EE

Eclipse Krazo implements [Jakarta MVC]({{ site.links.spec }}), the action-based web framework of Jakarta EE.
Controllers are Jakarta REST resources and CDI beans, so you build web applications with the APIs you already know.
Krazo works with Eclipse Jersey and RESTEasy, and has a well-defined SPI for other implementations.

<ul class="fa-ul krazo-checks">
  <li><i class="fa-li fa fa-check"></i>Controllers, models and views with <code>@Controller</code>, <code>Models</code> and <code>@View</code></li>
  <li><i class="fa-li fa fa-check"></i>Data binding and validation with <code>@MvcBinding</code> and <code>BindingResult</code></li>
  <li><i class="fa-li fa fa-check"></i>CSRF protection, HTML and JavaScript encoders, and URI building in views</li>
  <li><i class="fa-li fa fa-check"></i>Jakarta Pages views, and Thymeleaf, Freemarker, Handlebars, Mustache and more with
    <a href="https://github.com/eclipse-ee4j/krazo-extensions">Krazo Extensions</a></li>
</ul>

<a class="btn btn-primary" href="{{ '/documentation/latest/index.html' | relative_url }}"><i class="fa fa-book"></i> Read the user guide</a>

</div>
<div markdown="1">

```java
@Path("hello")
@Controller
@RequestScoped
public class HelloController {

    @Inject
    private Models models;

    @GET
    public String hello(@QueryParam("name") @DefaultValue("World")
                        String name) {
        models.put("name", name);
        return "hello.jsp";
    }
}
```

```html
<!-- WEB-INF/views/hello.jsp -->
<h1>Hello ${mvc.encoders.html(name)}!</h1>
```

</div>
</div>
</section>

<section class="krazo-section">
<h2>Runs on your runtime</h2>
<p class="krazo-lead">Krazo builds on the Jakarta REST implementation of your runtime, so you add one module.</p>
<div class="krazo-tiles">
  <a class="krazo-tile" href="{{ '/downloads/' | append: site.data.releases[0].version | append: '.html#eclipse-jersey' | relative_url }}">
    <i class="fa fa-server"></i>
    <h3>GlassFish and Payara</h3>
    <p>Eclipse Jersey, with <code>krazo-jersey</code></p>
  </a>
  <a class="krazo-tile" href="{{ '/downloads/' | append: site.data.releases[0].version | append: '.html#resteasy' | relative_url }}">
    <i class="fa fa-server"></i>
    <h3>WildFly and Open Liberty</h3>
    <p>RESTEasy, with <code>krazo-resteasy</code></p>
  </a>
  <a class="krazo-tile krazo-tile-preview" href="{{ '/downloads/#apache-tomcat' | relative_url }}">
    <i class="fa fa-flask"></i>
    <h3>Apache Tomcat <span class="krazo-tag krazo-tag-new">4.1 preview</span></h3>
    <p>Everything in one dependency, <code>krazo-tomcat</code></p>
  </a>
  <a class="krazo-tile krazo-tile-preview" href="{{ '/downloads/#eclipse-jetty' | relative_url }}">
    <i class="fa fa-flask"></i>
    <h3>Eclipse Jetty <span class="krazo-tag krazo-tag-new">4.1 preview</span></h3>
    <p>Everything in one dependency, <code>krazo-jetty</code></p>
  </a>
</div>
</section>

<section class="krazo-section">
<h2>Explore</h2>
<div class="krazo-tiles">
  <a class="krazo-tile" href="{{ '/downloads/' | relative_url }}">
    <i class="fa fa-download"></i>
    <h3>Downloads</h3>
    <p>Every release, with the dependencies for your runtime.</p>
  </a>
  <a class="krazo-tile" href="{{ '/documentation/latest/index.html' | relative_url }}">
    <i class="fa fa-book"></i>
    <h3>Documentation</h3>
    <p>The user guide for Eclipse Krazo {{ site.data.releases[0].version }}.</p>
  </a>
  <a class="krazo-tile" href="{{ '/certifications/' | relative_url }}">
    <i class="fa fa-certificate"></i>
    <h3>Compatibility</h3>
    <p>Jakarta MVC TCK results for each release.</p>
  </a>
  <a class="krazo-tile" href="{{ site.links.source }}">
    <i class="fa fa-github"></i>
    <h3>Source code</h3>
    <p>Issues, pull requests and examples on GitHub.</p>
  </a>
</div>
</section>
