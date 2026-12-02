@param edu.unam.talleres.cancelar.FormularioCancelacion formulario

@template.layout.marco(
        contenido = @`
        <h1>Cancelar una inscripción</h1>

        @if(formulario.mensaje() != null)
        <p class="alert alert-success">${formulario.mensaje()}</p>
        @endif
        @if(formulario.error() != null)
        <p class="alert alert-danger">${formulario.error()}</p>
        @endif

        @if(formulario.inscripciones().isEmpty())
        <p class="alert alert-info">No hay inscripciones vigentes.</p>
        @else
        <form method="post" action="/inscripciones/cancelar">
            <div class="mb-3">
                <label class="form-label" for="inscripcionId">Inscripción</label>
                <select class="form-select" id="inscripcionId" name="inscripcionId">
                    @for(var inscripcion : formulario.inscripciones())
                    @if(inscripcion.id().toString().equals(formulario.inscripcionId()))
                    <option value="${inscripcion.id()}" selected>${inscripcion.taller()} - ${inscripcion.nombre()} - ${inscripcion.documento()}</option>
                    @else
                    <option value="${inscripcion.id()}">${inscripcion.taller()} - ${inscripcion.nombre()} - ${inscripcion.documento()}</option>
                    @endif
                    @endfor
                </select>
            </div>
            <button class="btn btn-primary" type="submit">Cancelar</button>
        </form>
        @endif
        `,
        activo = "cancelar"
)
