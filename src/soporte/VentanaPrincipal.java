package soporte;

import javax.swing.JOptionPane;
import java.util.List;
import javax.swing.SwingWorker;
import javax.swing.table.DefaultTableModel;

public class VentanaPrincipal extends javax.swing.JFrame {
    
    private static final java.util.logging.Logger logger = java.util.logging.Logger.getLogger(VentanaPrincipal.class.getName());
    private final GestorSolicitudes gestor = new GestorSolicitudes();
    private DefaultTableModel modeloTabla;

    public VentanaPrincipal() {
        initComponents();
        setLocationRelativeTo(null);
        configurarTabla();
    }
    
    //Define las 8 columnas de la tabla y evita que se editen con doble clic
    private void configurarTabla() {
        String[] columnas = {
            "Folio", "Nombre", "Matrícula", "Correo",
            "Categoría", "Prioridad", "Descripción", "Estado"
        };
        modeloTabla = new DefaultTableModel(columnas, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
        tblSolicitudes.setModel(modeloTabla);
    }

    //Lee solicitudes.txt en un hilo secundario sin bloquear la ventana
    private void cargarTodasEnSegundoPlano() {
        //aqui se evita duplicar filas si presionas varias veces
        modeloTabla.setRowCount(0); 
        //aqui se desactiva el botón mientras carga
        btnMostrarTodas.setEnabled(false); 
        lblEstado.setText("Cargando registros...... wait more jeje....");

        SwingWorker<List<Solicitud>, Void> worker = new SwingWorker<List<Solicitud>, Void>() {
            @Override
            protected List<Solicitud> doInBackground() throws Exception {
                return gestor.leerTodas();
            }

            @Override
            protected void done() {
                try {
                    List<Solicitud> lista = get();
                    if (lista.isEmpty()) {
                        lblEstado.setText("Operacion terminada - no hay solicitudes registradas que sad :,v");
                        JOptionPane.showMessageDialog(VentanaPrincipal.this,
                            "El archivo esta vacio o aun no existen solicitudes",
                            "Sin registros :1", JOptionPane.INFORMATION_MESSAGE);
                    } else {
                        for (Solicitud s : lista) {
                            agregarFilaTabla(s);
                        }
                        lblEstado.setText("Operación terminada - Registros encontrados: " + lista.size()+ ":D");
                    }
                } catch (Exception ex) {
                    lblEstado.setText("Error al ler el archivo");
                    JOptionPane.showMessageDialog(VentanaPrincipal.this,
                        "No se pudieron leer los registros: " + ex.getMessage(),
                        "Error de lectura", JOptionPane.ERROR_MESSAGE);
                } finally {
                    //Reactiva el boton al terminar
                    btnMostrarTodas.setEnabled(true);
                }
            }
        };
        worker.execute();
    }

    private void agregarFilaTabla(Solicitud s) {
        modeloTabla.addRow(new Object[]{
            s.getFolio(), s.getNombre(), s.getMatricula(), s.getCorreo(),
            s.getCategoria(), s.getPrioridad(), s.getDescripcion(), s.getEstado()
        });
    }
    
    //Busca una solicitud por folio y la muestra en la tabla
    private void buscarSolicitud() {
        String folio = txtBuscarFolio.getText().trim();
        if (folio.isEmpty()) {
            JOptionPane.showMessageDialog(this, "Escribe un folio para buscar");
            return;
        }

        try {
            Solicitud s = gestor.buscarPorFolio(folio);
            modeloTabla.setRowCount(0);

            if (s == null) {
                lblEstado.setText("Folio no encontrado");
                JOptionPane.showMessageDialog(this, "No se encontró el folio: " + folio);
            } else {
                agregarFilaTabla(s);
                lblEstado.setText("Operación terminada: folio " + s.getFolio() + " encontrado");
                JOptionPane.showMessageDialog(this, "Solicitud encontrada: " + s.getFolio() + " (" + s.getEstado() + ")");
            }
        } catch (Exception ex) {
            lblEstado.setText("Error al buscar");
            JOptionPane.showMessageDialog(this, "Error: " + ex.getMessage());
        }
    }
    

    //Cambia el estado de un folio existente y refresca la tabla
    private void cambiarEstadoSolicitud() {
        String folio = txtBuscarFolio.getText().trim();
        String nuevoEstado = cmbNuevoEstado.getSelectedItem().toString();

        if (folio.isEmpty()) {
            JOptionPane.showMessageDialog(this, "Escribe el folio a actualizar");
            return;
        }

        try {
            if (gestor.actualizarEstado(folio, nuevoEstado)) {
                lblEstado.setText("Operacion terminada - estado actualizado a " + nuevoEstado + ".");
                JOptionPane.showMessageDialog(this, "Estado actualizado correctamente :)");
                cargarTodasEnSegundoPlano();
            } else {
                lblEstado.setText("Folio no encontrado");
                JOptionPane.showMessageDialog(this, "No existe el folio: " + folio);
            }
        } catch (Exception ex) {
            lblEstado.setText("Error al actualizar estado");
            JOptionPane.showMessageDialog(this, "Error: " + ex.getMessage());
        }
    }

    // Limpia los campos y la tabla sin borrar el archivo
    private void limpiarCampos() {
        txtNombre.setText("");
        txtMatricula.setText("");
        txtCorreo.setText("");
        txtCategoria.setText("");
        txtDescripcion.setText("");
        txtBuscarFolio.setText("");
        cmbPrioridad.setSelectedIndex(0);
        cmbNuevoEstado.setSelectedIndex(0);
        modeloTabla.setRowCount(0);
        lblEstado.setText("Campos limpiados");
    }
    
    
    private void registrarSolicitud() {
        String nombre = txtNombre.getText();
        String matricula = txtMatricula.getText();
        String correo = txtCorreo.getText();
        String categoria = txtCategoria.getText();
        String descripcion = txtDescripcion.getText();
        String prioridad = cmbPrioridad.getSelectedItem().toString();

        //Valida campos vacios y expresiones regulares
        String error = gestor.validarCampos(nombre, matricula, correo, categoria, descripcion);
        if (error != null) {
            JOptionPane.showMessageDialog(this, error, "Datos invalidos", JOptionPane.WARNING_MESSAGE);
            return;
        }

        try {
            //Genera folio unico y crea la solicitud con estado inicial pendiente
            String folio = gestor.generarFolioUnico();
            Solicitud nueva = new Solicitud(
                folio,
                nombre.trim(),
                matricula.trim(),
                correo.trim(),
                categoria.trim(),
                prioridad,
                descripcion.trim(),
                "Pendiente"
            );

            //Guarda en solicitudes.txt sin borrar registros anteriores
            gestor.registrarSolicitud(nueva);
            lblEstado.setText("Operacion terminada - solicitud " + folio + " registrada");

            JOptionPane.showMessageDialog(this,
                "Solicitud registrada correctamente :)\nFolio asignado: " + folio,
                "Registro exitoso :P", JOptionPane.INFORMATION_MESSAGE);

            //Limpia los 6 campos de captura
            txtNombre.setText("");
            txtMatricula.setText("");
            txtCorreo.setText("");
            txtCategoria.setText("");
            txtDescripcion.setText("");
            cmbPrioridad.setSelectedIndex(0);

        } catch (Exception ex) {
            lblEstado.setText("Error al guardar la solicitud :c");
            JOptionPane.showMessageDialog(this,
                "Error de archivo al registrar: " + ex.getMessage(),
                "Error :<", JOptionPane.ERROR_MESSAGE);
        }
    }

    
    @SuppressWarnings("unchecked")
    // <editor-fold defaultstate="collapsed" desc="Generated Code">//GEN-BEGIN:initComponents
    private void initComponents() {

        jScrollPane1 = new javax.swing.JScrollPane();
        jTable1 = new javax.swing.JTable();
        jPanel1 = new javax.swing.JPanel();
        jLabel1 = new javax.swing.JLabel();
        jLabel2 = new javax.swing.JLabel();
        jLabel3 = new javax.swing.JLabel();
        jLabel4 = new javax.swing.JLabel();
        jLabel5 = new javax.swing.JLabel();
        jLabel6 = new javax.swing.JLabel();
        txtNombre = new javax.swing.JTextField();
        txtCorreo = new javax.swing.JTextField();
        txtDescripcion = new javax.swing.JTextField();
        txtMatricula = new javax.swing.JTextField();
        txtCategoria = new javax.swing.JTextField();
        cmbPrioridad = new javax.swing.JComboBox<>();
        jLabel7 = new javax.swing.JLabel();
        btnRegistrarSolicitud = new javax.swing.JButton();
        btnMostrarTodas = new javax.swing.JButton();
        btnLimpiar = new javax.swing.JButton();
        jLabel8 = new javax.swing.JLabel();
        txtBuscarFolio = new javax.swing.JTextField();
        btnBuscar = new javax.swing.JButton();
        cmbNuevoEstado = new javax.swing.JComboBox<>();
        btnCambiarEstado = new javax.swing.JButton();
        jScrollPane2 = new javax.swing.JScrollPane();
        tblSolicitudes = new javax.swing.JTable();
        lblEstado = new javax.swing.JLabel();

        jTable1.setModel(new javax.swing.table.DefaultTableModel(
            new Object [][] {
                {null, null, null, null},
                {null, null, null, null},
                {null, null, null, null},
                {null, null, null, null}
            },
            new String [] {
                "Title 1", "Title 2", "Title 3", "Title 4"
            }
        ));
        jScrollPane1.setViewportView(jTable1);

        setDefaultCloseOperation(javax.swing.WindowConstants.EXIT_ON_CLOSE);
        setBackground(new java.awt.Color(0, 0, 0));

        jPanel1.setBackground(new java.awt.Color(102, 255, 204));
        jPanel1.setBorder(javax.swing.BorderFactory.createBevelBorder(javax.swing.border.BevelBorder.RAISED));

        jLabel1.setFont(new java.awt.Font("Ebrima", 1, 18)); // NOI18N
        jLabel1.setText("Sistema de Soporte Técnico");

        jLabel2.setFont(new java.awt.Font("Segoe UI", 0, 14)); // NOI18N
        jLabel2.setText("Nombre");

        jLabel3.setFont(new java.awt.Font("Segoe UI", 0, 14)); // NOI18N
        jLabel3.setText("Descripcion");

        jLabel4.setFont(new java.awt.Font("Segoe UI", 0, 14)); // NOI18N
        jLabel4.setText("Correo");

        jLabel5.setFont(new java.awt.Font("Segoe UI", 0, 14)); // NOI18N
        jLabel5.setText("Matricula");

        jLabel6.setFont(new java.awt.Font("Segoe UI", 0, 14)); // NOI18N
        jLabel6.setText("Categoria");

        cmbPrioridad.setFont(new java.awt.Font("Segoe UI", 0, 14)); // NOI18N
        cmbPrioridad.setModel(new javax.swing.DefaultComboBoxModel<>(new String[] { "Baja", "Media", "Alta" }));

        jLabel7.setFont(new java.awt.Font("Segoe UI", 0, 14)); // NOI18N
        jLabel7.setText("Prioridad");

        btnRegistrarSolicitud.setText("Registrar Solicitud");
        btnRegistrarSolicitud.setBorder(new javax.swing.border.SoftBevelBorder(javax.swing.border.BevelBorder.RAISED));
        btnRegistrarSolicitud.addActionListener(this::btnRegistrarSolicitudActionPerformed);

        btnMostrarTodas.setText("Mostrar todas");
        btnMostrarTodas.setBorder(new javax.swing.border.SoftBevelBorder(javax.swing.border.BevelBorder.RAISED));
        btnMostrarTodas.addActionListener(this::btnMostrarTodasActionPerformed);

        btnLimpiar.setText("Limpiar");
        btnLimpiar.setBorder(new javax.swing.border.SoftBevelBorder(javax.swing.border.BevelBorder.RAISED));
        btnLimpiar.addActionListener(this::btnLimpiarActionPerformed);

        jLabel8.setFont(new java.awt.Font("Segoe UI", 0, 14)); // NOI18N
        jLabel8.setText("Folio:");

        txtBuscarFolio.setText("                       ");
        txtBuscarFolio.addActionListener(this::txtBuscarFolioActionPerformed);

        btnBuscar.setText("Buscar");
        btnBuscar.setBorder(new javax.swing.border.SoftBevelBorder(javax.swing.border.BevelBorder.RAISED));
        btnBuscar.addActionListener(this::btnBuscarActionPerformed);

        cmbNuevoEstado.setFont(new java.awt.Font("Segoe UI", 0, 14)); // NOI18N
        cmbNuevoEstado.setModel(new javax.swing.DefaultComboBoxModel<>(new String[] { "Pendiente", "En proceso", "Resuelta" }));

        btnCambiarEstado.setText("Cambiar Estado");
        btnCambiarEstado.setBorder(new javax.swing.border.SoftBevelBorder(javax.swing.border.BevelBorder.RAISED));
        btnCambiarEstado.addActionListener(this::btnCambiarEstadoActionPerformed);

        tblSolicitudes.setModel(new javax.swing.table.DefaultTableModel(
            new Object [][] {
                {null, null, null, null},
                {null, null, null, null},
                {null, null, null, null},
                {null, null, null, null}
            },
            new String [] {
                "Title 1", "Title 2", "Title 3", "Title 4"
            }
        ));
        jScrollPane2.setViewportView(tblSolicitudes);

        lblEstado.setHorizontalAlignment(javax.swing.SwingConstants.LEFT);
        lblEstado.setText("Listo");

        javax.swing.GroupLayout jPanel1Layout = new javax.swing.GroupLayout(jPanel1);
        jPanel1.setLayout(jPanel1Layout);
        jPanel1Layout.setHorizontalGroup(
            jPanel1Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(jPanel1Layout.createSequentialGroup()
                .addGap(20, 20, 20)
                .addGroup(jPanel1Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                    .addGroup(jPanel1Layout.createSequentialGroup()
                        .addGroup(jPanel1Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING, false)
                            .addGroup(jPanel1Layout.createSequentialGroup()
                                .addComponent(jLabel4)
                                .addGap(40, 40, 40)
                                .addComponent(txtCorreo, javax.swing.GroupLayout.DEFAULT_SIZE, 159, Short.MAX_VALUE))
                            .addGroup(jPanel1Layout.createSequentialGroup()
                                .addComponent(jLabel2)
                                .addGap(32, 32, 32)
                                .addComponent(txtNombre)))
                        .addGap(77, 77, 77)
                        .addGroup(jPanel1Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.TRAILING)
                            .addComponent(jLabel5)
                            .addComponent(jLabel6))
                        .addGap(34, 34, 34)
                        .addGroup(jPanel1Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING, false)
                            .addComponent(txtMatricula, javax.swing.GroupLayout.DEFAULT_SIZE, 159, Short.MAX_VALUE)
                            .addComponent(txtCategoria))
                        .addContainerGap())
                    .addGroup(jPanel1Layout.createSequentialGroup()
                        .addGroup(jPanel1Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.TRAILING)
                            .addGroup(javax.swing.GroupLayout.Alignment.LEADING, jPanel1Layout.createSequentialGroup()
                                .addGroup(jPanel1Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING, false)
                                    .addGroup(jPanel1Layout.createSequentialGroup()
                                        .addComponent(cmbNuevoEstado, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                                        .addComponent(btnCambiarEstado))
                                    .addGroup(jPanel1Layout.createSequentialGroup()
                                        .addComponent(jLabel8)
                                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                                        .addComponent(txtBuscarFolio, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                                        .addComponent(btnBuscar))
                                    .addGroup(jPanel1Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.TRAILING, false)
                                        .addComponent(btnMostrarTodas, javax.swing.GroupLayout.Alignment.LEADING, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                                        .addComponent(btnLimpiar, javax.swing.GroupLayout.Alignment.LEADING, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                                        .addComponent(btnRegistrarSolicitud, javax.swing.GroupLayout.Alignment.LEADING, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE))
                                    .addComponent(lblEstado, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE))
                                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.UNRELATED)
                                .addComponent(jScrollPane2, javax.swing.GroupLayout.PREFERRED_SIZE, 358, javax.swing.GroupLayout.PREFERRED_SIZE)
                                .addGap(0, 0, Short.MAX_VALUE))
                            .addGroup(javax.swing.GroupLayout.Alignment.LEADING, jPanel1Layout.createSequentialGroup()
                                .addComponent(jLabel3)
                                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.UNRELATED)
                                .addComponent(txtDescripcion))
                            .addGroup(jPanel1Layout.createSequentialGroup()
                                .addGap(0, 0, Short.MAX_VALUE)
                                .addComponent(jLabel7)
                                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                                .addComponent(cmbPrioridad, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)))
                        .addContainerGap(23, Short.MAX_VALUE))))
            .addGroup(jPanel1Layout.createSequentialGroup()
                .addGap(182, 182, 182)
                .addComponent(jLabel1)
                .addGap(0, 0, Short.MAX_VALUE))
        );
        jPanel1Layout.setVerticalGroup(
            jPanel1Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(jPanel1Layout.createSequentialGroup()
                .addComponent(jLabel1)
                .addGap(37, 37, 37)
                .addGroup(jPanel1Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                    .addComponent(jLabel2)
                    .addComponent(jLabel5)
                    .addComponent(txtNombre, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addComponent(txtMatricula, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE))
                .addGap(10, 10, 10)
                .addGroup(jPanel1Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                    .addComponent(jLabel6)
                    .addComponent(txtCorreo, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addComponent(txtCategoria, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addComponent(jLabel4))
                .addGap(10, 10, 10)
                .addGroup(jPanel1Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                    .addComponent(jLabel3)
                    .addComponent(txtDescripcion, javax.swing.GroupLayout.PREFERRED_SIZE, 44, javax.swing.GroupLayout.PREFERRED_SIZE))
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                .addGroup(jPanel1Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                    .addComponent(cmbPrioridad, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addComponent(jLabel7))
                .addGap(9, 9, 9)
                .addGroup(jPanel1Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.TRAILING)
                    .addGroup(jPanel1Layout.createSequentialGroup()
                        .addComponent(btnRegistrarSolicitud, javax.swing.GroupLayout.PREFERRED_SIZE, 29, javax.swing.GroupLayout.PREFERRED_SIZE)
                        .addGap(15, 15, 15)
                        .addComponent(btnMostrarTodas, javax.swing.GroupLayout.PREFERRED_SIZE, 29, javax.swing.GroupLayout.PREFERRED_SIZE)
                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.UNRELATED)
                        .addComponent(btnLimpiar, javax.swing.GroupLayout.PREFERRED_SIZE, 31, javax.swing.GroupLayout.PREFERRED_SIZE)
                        .addGap(32, 32, 32)
                        .addGroup(jPanel1Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                            .addComponent(jLabel8)
                            .addComponent(txtBuscarFolio, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                            .addComponent(btnBuscar))
                        .addGap(15, 15, 15)
                        .addGroup(jPanel1Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                            .addComponent(cmbNuevoEstado, javax.swing.GroupLayout.PREFERRED_SIZE, 36, javax.swing.GroupLayout.PREFERRED_SIZE)
                            .addComponent(btnCambiarEstado, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE))
                        .addGap(129, 129, 129)
                        .addComponent(lblEstado, javax.swing.GroupLayout.PREFERRED_SIZE, 58, javax.swing.GroupLayout.PREFERRED_SIZE))
                    .addGroup(jPanel1Layout.createSequentialGroup()
                        .addGap(0, 0, Short.MAX_VALUE)
                        .addComponent(jScrollPane2, javax.swing.GroupLayout.PREFERRED_SIZE, 389, javax.swing.GroupLayout.PREFERRED_SIZE)))
                .addGap(20, 20, 20))
        );

        javax.swing.GroupLayout layout = new javax.swing.GroupLayout(getContentPane());
        getContentPane().setLayout(layout);
        layout.setHorizontalGroup(
            layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(layout.createSequentialGroup()
                .addContainerGap()
                .addComponent(jPanel1, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                .addContainerGap())
        );
        layout.setVerticalGroup(
            layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(layout.createSequentialGroup()
                .addContainerGap()
                .addComponent(jPanel1, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                .addContainerGap())
        );

        pack();
    }// </editor-fold>//GEN-END:initComponents

    private void btnRegistrarSolicitudActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnRegistrarSolicitudActionPerformed
        // TODO add your handling code here:
        registrarSolicitud();                                              
    }//GEN-LAST:event_btnRegistrarSolicitudActionPerformed

    private void btnMostrarTodasActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnMostrarTodasActionPerformed
        cargarTodasEnSegundoPlano();
    }//GEN-LAST:event_btnMostrarTodasActionPerformed

    private void btnBuscarActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnBuscarActionPerformed
        buscarSolicitud();
    }//GEN-LAST:event_btnBuscarActionPerformed

    private void btnCambiarEstadoActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnCambiarEstadoActionPerformed
        // TODO add your handling code here:
        cambiarEstadoSolicitud();
    }//GEN-LAST:event_btnCambiarEstadoActionPerformed

    private void btnLimpiarActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnLimpiarActionPerformed
        limpiarCampos();
    }//GEN-LAST:event_btnLimpiarActionPerformed

    private void txtBuscarFolioActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_txtBuscarFolioActionPerformed
        // TODO add your handling code here:
    }//GEN-LAST:event_txtBuscarFolioActionPerformed

    /**
     * @param args the command line arguments
     */
    public static void main(String args[]) {
        /* Set the Nimbus look and feel */
        //<editor-fold defaultstate="collapsed" desc=" Look and feel setting code (optional) ">
        /* If Nimbus (introduced in Java SE 6) is not available, stay with the default look and feel.
         * For details see http://download.oracle.com/javase/tutorial/uiswing/lookandfeel/plaf.html 
         */
        try {
            for (javax.swing.UIManager.LookAndFeelInfo info : javax.swing.UIManager.getInstalledLookAndFeels()) {
                if ("Nimbus".equals(info.getName())) {
                    javax.swing.UIManager.setLookAndFeel(info.getClassName());
                    break;
                }
            }
        } catch (ReflectiveOperationException | javax.swing.UnsupportedLookAndFeelException ex) {
            logger.log(java.util.logging.Level.SEVERE, null, ex);
        }
        //</editor-fold>

        /* Create and display the form */
        java.awt.EventQueue.invokeLater(() -> new VentanaPrincipal().setVisible(true));
    }

    // Variables declaration - do not modify//GEN-BEGIN:variables
    private javax.swing.JButton btnBuscar;
    private javax.swing.JButton btnCambiarEstado;
    private javax.swing.JButton btnLimpiar;
    private javax.swing.JButton btnMostrarTodas;
    private javax.swing.JButton btnRegistrarSolicitud;
    private javax.swing.JComboBox<String> cmbNuevoEstado;
    private javax.swing.JComboBox<String> cmbPrioridad;
    private javax.swing.JLabel jLabel1;
    private javax.swing.JLabel jLabel2;
    private javax.swing.JLabel jLabel3;
    private javax.swing.JLabel jLabel4;
    private javax.swing.JLabel jLabel5;
    private javax.swing.JLabel jLabel6;
    private javax.swing.JLabel jLabel7;
    private javax.swing.JLabel jLabel8;
    private javax.swing.JPanel jPanel1;
    private javax.swing.JScrollPane jScrollPane1;
    private javax.swing.JScrollPane jScrollPane2;
    private javax.swing.JTable jTable1;
    private javax.swing.JLabel lblEstado;
    private javax.swing.JTable tblSolicitudes;
    private javax.swing.JTextField txtBuscarFolio;
    private javax.swing.JTextField txtCategoria;
    private javax.swing.JTextField txtCorreo;
    private javax.swing.JTextField txtDescripcion;
    private javax.swing.JTextField txtMatricula;
    private javax.swing.JTextField txtNombre;
    // End of variables declaration//GEN-END:variables
}
