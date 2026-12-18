---
title: Compatibility
---

# Compatibility

Eclipse Krazo is a compatible implementation of [Jakarta MVC]({{ site.links.spec }}). Each certified release passes
the Jakarta MVC Technology Compatibility Kit (TCK). As the
[Eclipse Foundation TCK License](https://www.eclipse.org/legal/tck.php) requires, the results are published here.

{% assign by_spec = site.data.certifications | group_by: "mvc" %}
{% for spec in by_spec %}
<h2 id="jakarta-mvc-{{ spec.name | replace: '.', '-' }}">Jakarta MVC {{ spec.name }}</h2>

<table class="table table-striped krazo-compat-table">
  <colgroup>
    <col style="width: 9%">
    <col style="width: 31%">
    <col style="width: 11%">
    <col style="width: 9%">
    <col style="width: 20%">
    <col style="width: 20%">
  </colgroup>
  <thead>
    <tr>
      <th>Krazo</th>
      <th>Runtime</th>
      <th>Java</th>
      <th>TCK</th>
      <th>Result</th>
      <th>Report</th>
    </tr>
  </thead>
  <tbody>
    {% for cert in spec.items %}
    <tr>
      <td><a href="{{ '/downloads/' | append: cert.krazo | append: '.html' | relative_url }}">{{ cert.krazo }}</a></td>
      <td>{{ cert.runtime }}</td>
      <td>{{ cert.java }}</td>
      <td>{{ cert.tck }}</td>
      <td><span class="krazo-tck-pass"><i class="fa fa-check"></i> {{ cert.tests }}/{{ cert.tests }} passed</span></td>
      <td><a href="{{ '/certifications/jakarta-mvc/' | append: cert.report | relative_url }}"><i class="fa fa-file-text-o"></i> TCK results</a></td>
    </tr>
    {% endfor %}
  </tbody>
</table>
{% endfor %}

## Preview: Jakarta MVC {{ site.data.preview.mvc }}

{{ site.data.preview.name }} runs the Jakarta MVC {{ site.data.preview.mvc }} TCK, which is still in development, on
GlassFish, WildFly, Open Liberty, Apache Tomcat and Eclipse Jetty. These runs are not a certification. The
[preview section of the downloads page]({{ '/downloads/#preview' | relative_url }}) lists the results for each runtime.
