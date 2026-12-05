@param edu.unam.talleres.consultar.ConsultaFormulario formulario

@template.layout.marco(
        contenido = @`
        <h1>Consultar inscriptos</h1>

        <form method="get" action="/talleres">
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
            <button class="btn btn-primary" type="submit">Consultar</button>
        </form>

        @if(formulario.consultado())
        <h2 class="mt-4">Inscriptos de ${formulario.tallerNombre()}</h2>
        @if(formulario.inscriptos().isEmpty())
        <p class="alert alert-info">El taller no tiene inscriptos vigentes.</p>
        @else
        <table class="table">
            <thead>
                <tr>
                    <th>Nombre</th>
                    <th>Documento</th>
                </tr>
            </thead>
            <tbody>
                @for(var inscripto : formulario.inscriptos())
                <tr>
                    <td>${inscripto.nombre()}</td>
                    <td>${inscripto.documento()}</td>
                </tr>
                @endfor
            </tbody>
        </table>
        @endif
        @endif
        `,
        activo = "consultar"
)
