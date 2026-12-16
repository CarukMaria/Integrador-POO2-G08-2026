@param edu.unam.talleres.dto.FormularioCierre formulario

@template.layout.marco(
        contenido = @`
        <h1>Cerrar las inscripciones de un taller</h1>

        @if(formulario.mensaje() != null)
        <p class="alert alert-success">${formulario.mensaje()}</p>
        @endif
        @if(formulario.error() != null)
        <p class="alert alert-danger">${formulario.error()}</p>
        @endif

        @if(formulario.sinTalleres())
        <p class="alert alert-warning">No hay talleres con inscripción abierta.</p>
        @else
        <form method="post" action="/talleres/cerrar">
            <div class="mb-3">
                <label class="form-label" for="tallerId">Taller</label>
                <select class="form-select" id="tallerId" name="tallerId">
                    @for(var taller : formulario.talleres())
                    @if(taller.id().toString().equals(formulario.tallerId()))
                    <option value="${taller.id()}" selected>${taller.nombre()}</option>
                    @else
                    <option value="${taller.id()}">${taller.nombre()}</option>
                    @endif
                    @endfor
                </select>
            </div>
            <button class="btn btn-primary" type="submit">Cerrar inscripciones</button>
        </form>
        @endif
        `,
        activo = "cerrar"
)
