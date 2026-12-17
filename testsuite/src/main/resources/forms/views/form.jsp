<%@ page contentType="text/html;charset=UTF-8" language="java" %>
<!doctype html>
<html>
    <head>
        <title>Forms Method</title>
    </head>
    <body>
        <form id="form" action="forms" method="post">
            <input
                id="hidden-method"
                name="${mvc.hiddenMethodFieldName}"
                type="hidden"
                value="post"
            />
            <input
                type="hidden"
                name="${mvc.csrf.name}"
                value="${mvc.csrf.token}"
            />
            <input type="submit" name="submit" value="Click here" />
        </form>
    </body>
</html>
