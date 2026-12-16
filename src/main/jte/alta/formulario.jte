@param edu.unam.talleres.dto.FormularioAltaTaller formulario

@template.layout.marco(
        contenido = @`
        <h1>Dar de alta un taller</h1>

        @if(formulario.mensaje() != null)
        <p class="alert alert-success">${formulario.mensaje()}</p>
        @endif
        @if(formulario.error() != null)
        <p class="alert alert-danger">${formulario.error()}</p>
        @endif

        <form method="post" action="/talleres">
            <div class="mb-3">
                <label class="form-label" for="nombre">Nombre</label>
                <input class="form-control" id="nombre" name="nombre" type="text" value="${formulario.nombre()}"/>
            </div>
            <div class="mb-3">
                <label class="form-label" for="fechaInicio">Fecha de inicio del taller</label>
                <input class="form-control" id="fechaInicio" name="fechaInicio" type="text" placeholder="dd/mm/aaaa" value="${formulario.fechaInicio()}"/>
            </div>
            <div class="mb-3">
                <label class="form-label" for="fechaLimiteInscripcion">Fecha límite de inscripción</label>
                <input class="form-control" id="fechaLimiteInscripcion" name="fechaLimiteInscripcion" type="text" placeholder="dd/mm/aaaa" value="${formulario.fechaLimiteInscripcion()}"/>
            </div>
            <div class="mb-3">
                <label class="form-label" for="cupo">Cupo</label>
                <input class="form-control" id="cupo" name="cupo" type="text" value="${formulario.cupo()}"/>
            </div>
            <button class="btn btn-primary" type="submit">Dar de alta</button>
        </form>
        `,
        activo = "alta"
)
