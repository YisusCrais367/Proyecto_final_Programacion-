package soporte;

import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.File;
import java.io.FileReader;
import java.io.FileWriter;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

public class GestorSolicitudes {

    private static final String ARCHIVO = "solicitudes.txt";

    //Las expresiones regulares 
    private static final String REGEX_NOMBRE = "^[a-zA-ZáéíóúÁÉÍÓÚñÑ\\s]+$";
    private static final String REGEX_MATRICULA = "^\\d{6}$";
    private static final String REGEX_CORREO = "^[\\w.-]+@[\\w.-]+\\.[a-zA-Z]{2,}$";

    // Valida todos los campos del formulario que retorna null si todo es valido o el mensaje de error
    public String validarCampos(String nombre, String matricula, String correo, String categoria, String descripcion) {
        if (nombre == null || nombre.trim().isEmpty() ||
            matricula == null || matricula.trim().isEmpty() ||
            correo == null || correo.trim().isEmpty() ||
            categoria == null || categoria.trim().isEmpty() ||
            descripcion == null || descripcion.trim().isEmpty()) {
            return "Todos los campos obligatorios deben contener informacion";
        }

        if (!nombre.trim().matches(REGEX_NOMBRE)) {
            return "El nombre solo debe contener letras, espacios, acentos y ñ (sin números ni simbolos)";
        }

        if (!matricula.trim().matches(REGEX_MATRICULA)) {
            return "La matricula debe tener exactamente 6 digitos";
        }

        if (!correo.trim().matches(REGEX_CORREO)) {
            return "El correo electronico no es valido";
        }

        int longitudDesc = descripcion.trim().length();
        if (longitudDesc < 10 || longitudDesc > 200) {
            return "La descripcion debe tener entre 10 y 200 caracteres (orita son: " + longitudDesc + ")";
        }

        // Validación exitosa
        return null; 
    }

    //Genera un folio consecutivo unico verificando que no exista en el archivo
    public String generarFolioUnico() throws IOException {
        List<Solicitud> existentes = leerTodas();
        int numero = existentes.size() + 1;
        String folio;

        do {
            folio = String.format("ST%03d", numero);
            numero++;
        } while (existeFolio(folio, existentes));

        return folio;
    }

    private boolean existeFolio(String folio, List<Solicitud> lista) {
        for (Solicitud s : lista) {
            if (s.getFolio().equalsIgnoreCase(folio)) {
                return true;
            }
        }
        return false;
    }

    //Guarda una nueva solicitud al final del archivo sin borrar las anteriores
    public void registrarSolicitud(Solicitud nueva) throws IOException {
        List<Solicitud> existentes = leerTodas();
        if (existeFolio(nueva.getFolio(), existentes)) {
            throw new IOException("El folio " + nueva.getFolio() + " ya existe");
        }

        try (BufferedWriter bw = new BufferedWriter(new FileWriter(ARCHIVO, true))) {
            bw.write(nueva.toFormatoArchivo());
            bw.newLine();
        }
    }

    //Lee todas las solicitudes almacenadas en solicitudes.txt
    public List<Solicitud> leerTodas() throws IOException {
        List<Solicitud> lista = new ArrayList<>();
        File file = new File(ARCHIVO);

        //Si no existe aun retorna lista vacia sin lanzar error
        if (!file.exists()) {
            return lista;
        }

        try (BufferedReader br = new BufferedReader(new FileReader(file))) {
            String linea;
            while ((linea = br.readLine()) != null) {
                if (!linea.trim().isEmpty()) {
                    Solicitud s = Solicitud.desdeLineaArchivo(linea);
                    if (s != null) {
                        lista.add(s);
                    }
                }
            }
        }
        return lista;
    }

    //Busca una solicitud directamente en el archivo por su folio
    public Solicitud buscarPorFolio(String folioBuscado) throws IOException {
        if (folioBuscado == null || folioBuscado.trim().isEmpty()) {
            return null;
        }
        List<Solicitud> lista = leerTodas();
        for (Solicitud s : lista) {
            if (s.getFolio().equalsIgnoreCase(folioBuscado.trim())) {
                return s;
            }
        }
        return null;
    }

    //Actualiza el estado de una solicitud y reescribe el archivo conservando los demas registros
    public boolean actualizarEstado(String folio, String nuevoEstado) throws IOException {
        List<Solicitud> lista = leerTodas();
        boolean encontrado = false;

        for (Solicitud s : lista) {
            if (s.getFolio().equalsIgnoreCase(folio.trim())) {
                s.setEstado(nuevoEstado);
                encontrado = true;
                break;
            }
        }

        if (!encontrado) {
            return false;
        }

        //Sobrescribe el archivo con la lista actualizada
        try (BufferedWriter bw = new BufferedWriter(new FileWriter(ARCHIVO, false))) {
            for (Solicitud s : lista) {
                bw.write(s.toFormatoArchivo());
                bw.newLine();
            }
        }
        return true;
    }
}
