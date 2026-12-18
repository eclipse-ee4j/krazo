<%@ page contentType="text/html;charset=UTF-8" language="java" %>
<!doctype html>
<html>
<head>
    <title>Converter annotations test</title>
</head>
<body>
    <h1>Converter annotations test</h1>
    <form id="form" action="converter-annotations" method="post" accept-charset="utf-8">
        <input type="hidden" name="${mvc.csrf.name}" value="${mvc.csrf.token}"/>
        <input type="text" name="number" value="1000.0"/>
        <input type="hidden" name="${mvc.csrf.name}"
                value="${mvc.csrf.token}"/>
        <input type="submit" name="submit" value="Click here"/>
    </form>
</body>
</html>
