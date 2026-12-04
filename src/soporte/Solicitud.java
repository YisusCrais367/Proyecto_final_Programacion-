package soporte;

public class Solicitud {
    private final String folio;
    private final String nombre;
    private final String matricula;
    private final String correo;
    private final String categoria;
    private final String prioridad;
    private final String descripcion;
    private String estado;

    public Solicitud(String folio, String nombre, String matricula, String correo,
                     String categoria, String prioridad, String descripcion, String estado) {
        this.folio = folio;
        this.nombre = nombre;
        this.matricula = matricula;
        this.correo = correo;
        this.categoria = categoria;
        this.prioridad = prioridad;
        this.descripcion = descripcion;
        this.estado = estado;
    }

    public String toFormatoArchivo() {
        String descSegura = descripcion.replace("|", "-")
                                       .replaceAll("[\\r\\n]+", " ")
                                       .trim();

        return String.join("|",
                folio.trim(),
                nombre.trim(),
                matricula.trim(),
                correo.trim(),
                categoria.trim(),
                prioridad.trim(),
                descSegura,
                estado.trim()
        );
    }

 
    public static Solicitud desdeLineaArchivo(String linea) {
        if (linea == null || linea.trim().isEmpty()) {
            return null;
        }
        
        String[] partes = linea.split("\\|", -1);
        if (partes.length != 8) {
            return null;
        }
        return new Solicitud(
                partes[0].trim(),
                partes[1].trim(),
                partes[2].trim(),
                partes[3].trim(),
                partes[4].trim(),
                partes[5].trim(),
                partes[6].trim(),
                partes[7].trim()
        );
    }

    public String getFolio() { return folio; }
    public String getNombre() { return nombre; }
    public String getMatricula() { return matricula; }
    public String getCorreo() { return correo; }
    public String getCategoria() { return categoria; }
    public String getPrioridad() { return prioridad; }
    public String getDescripcion() { return descripcion; }
    public String getEstado() { return estado; }

    public void setEstado(String estado) { this.estado = estado; }
}