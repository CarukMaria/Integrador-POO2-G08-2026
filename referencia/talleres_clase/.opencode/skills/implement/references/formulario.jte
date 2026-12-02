@param org.example.prestamo.FormularioPrestamo formulario

<!DOCTYPE html>
<html lang="es">
<head>
    <meta charset="utf-8"/>
    <title>${formulario.titulo()}</title>
</head>
<body>
<h1>${formulario.titulo()}</h1>

@if(formulario.error() != null)
<p>${formulario.error()}</p>
@endif

<form method="post" action="${formulario.accion()}">
    <label>
        Socio
        <select name="socioId">
            @for(var socio : formulario.socios())
            <option value="${socio.id()}">${socio.nombre()}</option>
            @endfor
        </select>
    </label>
    <label>
        Copia
        <select name="copiaId">
            @for(var copia : formulario.copias())
            <option value="${copia.id()}">${copia.descripcion()}</option>
            @endfor
        </select>
    </label>
    <button type="submit">Confirmar</button>
</form>
</body>
</html>
