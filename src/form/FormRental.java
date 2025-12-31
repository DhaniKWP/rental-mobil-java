/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/GUIForms/JFrame.java to edit this template
 */
package form;

import config.Koneksi;
import javax.swing.table.DefaultTableModel;
import com.toedter.calendar.JDateChooser;
import java.sql.*;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.temporal.ChronoUnit;
import javax.swing.JOptionPane;



/**
 *
 * @author macbook
 */
public class FormRental extends javax.swing.JFrame {

    Connection conn;
    DefaultTableModel modelRental;
    int idRental = 0;
    boolean isLoading = false;
    boolean isEdit = false;
    int idMobilLama = 0;
    
    public FormRental() {
        initComponents();
        conn = Koneksi.getConnection();

        loadCustomer();
        loadMobil();

        txtHari.setEditable(false);
        txtBayar.setEditable(false);
        btnSimpan.setEnabled(false);
        
        cmbMobil.addActionListener(e -> {
            if (isEdit) {
                hitungTotalEdit();
            } else {
                updateHargaDanTotal();
            }
        });

        dcSewa.addPropertyChangeListener("date", evt -> {
            if (isEdit) {
                hitungTotalEdit();
            } else {
                updateHargaDanTotal();
            }
        });

        dcKembali.addPropertyChangeListener("date", evt -> {
            if (isEdit) {
                hitungTotalEdit();
            } else {
                updateHargaDanTotal();
            }
        });
        
        initTableRental();
        loadRental();
        btnUpdate.setEnabled(false);

    }
    
    private void loadCustomer() {
        try {
            cmbCustomer.removeAllItems();
            String sql = "SELECT id_customer, nama FROM customer";
            Statement st = conn.createStatement();
            ResultSet rs = st.executeQuery(sql);

            while (rs.next()) {
                cmbCustomer.addItem(
                    rs.getInt("id_customer") + " - " + rs.getString("nama")
                );
            }
        } catch (Exception e) {
            JOptionPane.showMessageDialog(this, e.getMessage());
        }
    }
    
    private void loadMobil() {
        try {
            cmbMobil.removeAllItems();

            String sql = """
                SELECT id_mobil, merk, tipe
                FROM mobil
                WHERE status = 'tersedia'
            """;

            Statement st = conn.createStatement();
            ResultSet rs = st.executeQuery(sql);

            while (rs.next()) {
                cmbMobil.addItem(
                    rs.getInt("id_mobil") + " - " +
                    rs.getString("merk") + " " +
                    rs.getString("tipe")
                );
            }

            cmbMobil.setSelectedIndex(-1);

        } catch (Exception e) {
            JOptionPane.showMessageDialog(this, e.getMessage());
        }
    }
    
    private void loadMobilEdit(int idMobilDipakai) {
        try {
            cmbMobil.removeAllItems();

            String sql = """
                SELECT id_mobil, merk, tipe
                FROM mobil
                WHERE status = 'tersedia'
                   OR id_mobil = ?
            """;

            PreparedStatement ps = conn.prepareStatement(sql);
            ps.setInt(1, idMobilDipakai);
            ResultSet rs = ps.executeQuery();

            while (rs.next()) {
                cmbMobil.addItem(
                    rs.getInt("id_mobil") + " - " +
                    rs.getString("merk") + " " +
                    rs.getString("tipe")
                );
            }

        } catch (Exception e) {
            JOptionPane.showMessageDialog(this, e.getMessage());
        }
    }

    
    private void initTableRental() {
        modelRental = new DefaultTableModel();
        modelRental.addColumn("ID");
        modelRental.addColumn("Customer");
        modelRental.addColumn("Mobil");
        modelRental.addColumn("Tgl Sewa");
        modelRental.addColumn("Tgl Kembali");
        modelRental.addColumn("Total Bayar");
        modelRental.addColumn("Status");

        tblRental.setModel(modelRental);
    }
    
    private void loadRental() {
        modelRental.setRowCount(0);

        try {
            String sql = """
                SELECT r.id_rental,
                       c.nama,
                       CONCAT(m.merk,' ',m.tipe),
                       r.tanggal_sewa,
                       r.tanggal_kembali,
                       r.total_bayar,
                       r.status
                FROM rental r
                JOIN customer c ON r.id_customer = c.id_customer
                JOIN mobil m ON r.id_mobil = m.id_mobil
                ORDER BY r.id_rental DESC
            """;

            Statement st = conn.createStatement();
            ResultSet rs = st.executeQuery(sql);

            while (rs.next()) {
                modelRental.addRow(new Object[]{
                    rs.getInt(1),
                    rs.getString(2),
                    rs.getString(3),
                    rs.getDate(4),
                    rs.getDate(5),
                    rs.getInt(6),
                    rs.getString(7)
                });
            }
        } catch (Exception e) {
            JOptionPane.showMessageDialog(this, e.getMessage());
        }
    }


    
    private void hitungTotal(int hargaPerHari) {
        try {
            LocalDate sewa = dcSewa.getDate()
                    .toInstant().atZone(ZoneId.systemDefault()).toLocalDate();
            LocalDate kembali = dcKembali.getDate()
                    .toInstant().atZone(ZoneId.systemDefault()).toLocalDate();

            long hari = ChronoUnit.DAYS.between(sewa, kembali);
            if (hari <= 0) {
                txtHari.setText("");
                txtBayar.setText("");
                return;
            }

            txtHari.setText(String.valueOf(hari));
            txtBayar.setText(String.valueOf(hari * hargaPerHari));

            
            if (!isEdit) {
                btnSimpan.setEnabled(true);
            }

        } catch (Exception e) {
        
        }
    }

    
    private void updateHargaDanTotal() {
        if (isLoading) return;
        try {
            if (cmbMobil.getSelectedItem() == null) return;
            if (dcSewa.getDate() == null || dcKembali.getDate() == null) return;

            int idMobil = Integer.parseInt(
                cmbMobil.getSelectedItem().toString().split(" - ")[0]
            );

            String sql = "SELECT harga_sewa_per_hari FROM mobil WHERE id_mobil=?";
            PreparedStatement ps = conn.prepareStatement(sql);
            ps.setInt(1, idMobil);
            ResultSet rs = ps.executeQuery();

            if (rs.next()) {
                int harga = rs.getInt("harga_sewa_per_hari");
                hitungTotal(harga);
            }
        } catch (Exception e) {
            btnSimpan.setEnabled(false);
        }
    }
    
    private void hitungTotalEdit() {
        try {
            if (cmbMobil.getSelectedItem() == null) return;
            if (dcSewa.getDate() == null || dcKembali.getDate() == null) return;

            LocalDate sewa = dcSewa.getDate().toInstant()
                    .atZone(ZoneId.systemDefault()).toLocalDate();
            LocalDate kembali = dcKembali.getDate().toInstant()
                    .atZone(ZoneId.systemDefault()).toLocalDate();

            long hari = ChronoUnit.DAYS.between(sewa, kembali);
            if (hari <= 0) return;

            txtHari.setText(String.valueOf(hari));

            int idMobil = Integer.parseInt(
                    cmbMobil.getSelectedItem().toString().split(" - ")[0]
            );

            String sql = "SELECT harga_sewa_per_hari FROM mobil WHERE id_mobil=?";
            PreparedStatement ps = conn.prepareStatement(sql);
            ps.setInt(1, idMobil);
            ResultSet rs = ps.executeQuery();

            if (rs.next()) {
                int total = (int) hari * rs.getInt("harga_sewa_per_hari");
                txtBayar.setText(String.valueOf(total));
            }

        } catch (Exception e) {
            // aman
        }
    }
    
    private void resetForm() {
        
        isEdit = false;
        idRental = 0;

        dcSewa.setDate(null);
        dcKembali.setDate(null);
        txtHari.setText("");
        txtBayar.setText("");

        cmbCustomer.setSelectedIndex(-1);
        cmbMobil.setSelectedIndex(-1);

        cmbCustomer.setEnabled(true);
        cmbMobil.setEnabled(true);
        dcSewa.setEnabled(true);

        btnSimpan.setEnabled(false);
        btnUpdate.setEnabled(false);

        tblRental.clearSelection();
    }

    private void selectComboById(javax.swing.JComboBox<String> combo, int id) {
        for (int i = 0; i < combo.getItemCount(); i++) {
            String item = combo.getItemAt(i);
            int itemId = Integer.parseInt(item.split(" - ")[0]);
            if (itemId == id) {
                combo.setSelectedIndex(i);
                break;
            }
        }
    }



    /**
     * This method is called from within the constructor to initialize the form.
     * WARNING: Do NOT modify this code. The content of this method is always
     * regenerated by the Form Editor.
     */
    @SuppressWarnings("unchecked")
    // <editor-fold defaultstate="collapsed" desc="Generated Code">//GEN-BEGIN:initComponents
    private void initComponents() {

        popupMenu1 = new java.awt.PopupMenu();
        jLabel1 = new javax.swing.JLabel();
        jPanel1 = new javax.swing.JPanel();
        jLabel2 = new javax.swing.JLabel();
        jLabel3 = new javax.swing.JLabel();
        jLabel4 = new javax.swing.JLabel();
        jLabel5 = new javax.swing.JLabel();
        jLabel6 = new javax.swing.JLabel();
        jLabel7 = new javax.swing.JLabel();
        jPanel2 = new javax.swing.JPanel();
        txtHari = new javax.swing.JTextField();
        txtBayar = new javax.swing.JTextField();
        cmbMobil = new javax.swing.JComboBox<>();
        cmbCustomer = new javax.swing.JComboBox<>();
        dcSewa = new com.toedter.calendar.JDateChooser();
        dcKembali = new com.toedter.calendar.JDateChooser();
        jPanel3 = new javax.swing.JPanel();
        btnSimpan = new javax.swing.JButton();
        btnUpdate = new javax.swing.JButton();
        btnReset = new javax.swing.JButton();
        jPanel4 = new javax.swing.JPanel();
        jScrollPane1 = new javax.swing.JScrollPane();
        tblRental = new javax.swing.JTable();

        popupMenu1.setLabel("popupMenu1");

        setDefaultCloseOperation(javax.swing.WindowConstants.DISPOSE_ON_CLOSE);

        jLabel1.setText("TRANSAKSI RENTAL");

        jLabel2.setText("Customer");

        jLabel3.setText("Mobil");

        jLabel4.setText("Tanggal Kembali");

        jLabel5.setText("Tanggal Sewa");

        jLabel6.setText("Total Hari");

        jLabel7.setText("Total Bayar");

        javax.swing.GroupLayout jPanel1Layout = new javax.swing.GroupLayout(jPanel1);
        jPanel1.setLayout(jPanel1Layout);
        jPanel1Layout.setHorizontalGroup(
            jPanel1Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(jPanel1Layout.createSequentialGroup()
                .addContainerGap()
                .addGroup(jPanel1Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                    .addComponent(jLabel2)
                    .addComponent(jLabel3)
                    .addComponent(jLabel5)
                    .addComponent(jLabel4)
                    .addComponent(jLabel6)
                    .addComponent(jLabel7))
                .addContainerGap(31, Short.MAX_VALUE))
        );
        jPanel1Layout.setVerticalGroup(
            jPanel1Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(jPanel1Layout.createSequentialGroup()
                .addGap(16, 16, 16)
                .addComponent(jLabel2)
                .addGap(27, 27, 27)
                .addComponent(jLabel3)
                .addGap(18, 18, 18)
                .addComponent(jLabel5)
                .addGap(26, 26, 26)
                .addComponent(jLabel4, javax.swing.GroupLayout.PREFERRED_SIZE, 17, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(28, 28, 28)
                .addComponent(jLabel6)
                .addGap(18, 18, 18)
                .addComponent(jLabel7, javax.swing.GroupLayout.PREFERRED_SIZE, 25, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addContainerGap(javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE))
        );

        cmbMobil.setModel(new javax.swing.DefaultComboBoxModel<>(new String[] { "Item 1", "Item 2", "Item 3", "Item 4" }));

        cmbCustomer.setModel(new javax.swing.DefaultComboBoxModel<>(new String[] { "Item 1", "Item 2", "Item 3", "Item 4" }));

        dcSewa.setDateFormatString("yyyy-MM-dd");

        dcKembali.setDateFormatString("yyyy-MM-dd");

        javax.swing.GroupLayout jPanel2Layout = new javax.swing.GroupLayout(jPanel2);
        jPanel2.setLayout(jPanel2Layout);
        jPanel2Layout.setHorizontalGroup(
            jPanel2Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(jPanel2Layout.createSequentialGroup()
                .addContainerGap()
                .addGroup(jPanel2Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                    .addComponent(cmbCustomer, 0, 145, Short.MAX_VALUE)
                    .addComponent(cmbMobil, 0, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                    .addComponent(txtHari)
                    .addComponent(txtBayar)
                    .addComponent(dcKembali, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                    .addComponent(dcSewa, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE))
                .addContainerGap())
        );
        jPanel2Layout.setVerticalGroup(
            jPanel2Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(jPanel2Layout.createSequentialGroup()
                .addGap(14, 14, 14)
                .addComponent(cmbCustomer, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.UNRELATED)
                .addComponent(cmbMobil, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.UNRELATED)
                .addComponent(dcSewa, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.UNRELATED)
                .addComponent(dcKembali, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(12, 12, 12)
                .addComponent(txtHari, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.UNRELATED)
                .addComponent(txtBayar, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addContainerGap(javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE))
        );

        btnSimpan.setText("Simpan Rental");
        btnSimpan.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                btnSimpanActionPerformed(evt);
            }
        });

        btnUpdate.setText("Update");
        btnUpdate.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                btnUpdateActionPerformed(evt);
            }
        });

        btnReset.setText("Reset");
        btnReset.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                btnResetActionPerformed(evt);
            }
        });

        javax.swing.GroupLayout jPanel3Layout = new javax.swing.GroupLayout(jPanel3);
        jPanel3.setLayout(jPanel3Layout);
        jPanel3Layout.setHorizontalGroup(
            jPanel3Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(jPanel3Layout.createSequentialGroup()
                .addGap(16, 16, 16)
                .addComponent(btnSimpan)
                .addGap(18, 18, 18)
                .addComponent(btnUpdate, javax.swing.GroupLayout.PREFERRED_SIZE, 113, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(18, 18, 18)
                .addComponent(btnReset, javax.swing.GroupLayout.PREFERRED_SIZE, 113, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addContainerGap(javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE))
        );
        jPanel3Layout.setVerticalGroup(
            jPanel3Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(jPanel3Layout.createSequentialGroup()
                .addContainerGap()
                .addGroup(jPanel3Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                    .addComponent(btnSimpan)
                    .addComponent(btnUpdate)
                    .addComponent(btnReset))
                .addContainerGap(12, Short.MAX_VALUE))
        );

        tblRental.setModel(new javax.swing.table.DefaultTableModel(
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
        tblRental.addMouseListener(new java.awt.event.MouseAdapter() {
            public void mouseClicked(java.awt.event.MouseEvent evt) {
                tblRentalMouseClicked(evt);
            }
        });
        jScrollPane1.setViewportView(tblRental);

        javax.swing.GroupLayout jPanel4Layout = new javax.swing.GroupLayout(jPanel4);
        jPanel4.setLayout(jPanel4Layout);
        jPanel4Layout.setHorizontalGroup(
            jPanel4Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(jPanel4Layout.createSequentialGroup()
                .addComponent(jScrollPane1, javax.swing.GroupLayout.PREFERRED_SIZE, 546, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 0, Short.MAX_VALUE))
        );
        jPanel4Layout.setVerticalGroup(
            jPanel4Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(javax.swing.GroupLayout.Alignment.TRAILING, jPanel4Layout.createSequentialGroup()
                .addContainerGap(javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                .addComponent(jScrollPane1, javax.swing.GroupLayout.PREFERRED_SIZE, 229, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addContainerGap())
        );

        javax.swing.GroupLayout layout = new javax.swing.GroupLayout(getContentPane());
        getContentPane().setLayout(layout);
        layout.setHorizontalGroup(
            layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(layout.createSequentialGroup()
                .addGap(20, 20, 20)
                .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                    .addGroup(layout.createSequentialGroup()
                        .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                            .addGroup(layout.createSequentialGroup()
                                .addComponent(jPanel1, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                                .addGap(18, 18, 18)
                                .addComponent(jPanel2, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE))
                            .addComponent(jLabel1))
                        .addGap(18, 18, 18)
                        .addComponent(jPanel4, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE))
                    .addComponent(jPanel3, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE))
                .addContainerGap(javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE))
        );
        layout.setVerticalGroup(
            layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(layout.createSequentialGroup()
                .addContainerGap(javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                .addComponent(jLabel1, javax.swing.GroupLayout.PREFERRED_SIZE, 26, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.UNRELATED)
                .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                    .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING, false)
                        .addComponent(jPanel2, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                        .addComponent(jPanel1, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE))
                    .addComponent(jPanel4, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE))
                .addGap(18, 18, 18)
                .addComponent(jPanel3, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addContainerGap())
        );

        pack();
        setLocationRelativeTo(null);
    }// </editor-fold>//GEN-END:initComponents

    private void btnSimpanActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnSimpanActionPerformed
        // TODO add your handling code here:
        if (cmbCustomer.getSelectedItem() == null ||
            cmbMobil.getSelectedItem() == null ||
            dcSewa.getDate() == null ||
            dcKembali.getDate() == null ||
            txtHari.getText().isEmpty() ||
            txtBayar.getText().isEmpty()) {

            JOptionPane.showMessageDialog(this,
                "Lengkapi data rental terlebih dahulu!");
            return;
        }

        int confirm = JOptionPane.showConfirmDialog(
            this,
            "Simpan transaksi rental ini?",
            "Konfirmasi",
            JOptionPane.YES_NO_OPTION
        );
        if (confirm != JOptionPane.YES_OPTION) return;

        try {
            conn.setAutoCommit(false);

            int idCustomer = Integer.parseInt(
                cmbCustomer.getSelectedItem().toString().split(" - ")[0]
            );
            int idMobil = Integer.parseInt(
                cmbMobil.getSelectedItem().toString().split(" - ")[0]
            );
            
            String cek = "SELECT status FROM mobil WHERE id_mobil=?";
            PreparedStatement cekPs = conn.prepareStatement(cek);
            cekPs.setInt(1, idMobil);
            ResultSet cekRs = cekPs.executeQuery();

            if (cekRs.next() && !cekRs.getString("status").equals("tersedia")) {
                JOptionPane.showMessageDialog(this, "Mobil sedang disewa!");
                return;
            }
            
            String sql = "INSERT INTO rental "
                    + "(id_customer, id_mobil, tanggal_sewa, tanggal_kembali, total_hari, total_bayar, status) "
                    + "VALUES (?, ?, ?, ?, ?, ?, 'disewa')";

            PreparedStatement ps = conn.prepareStatement(sql);
            ps.setInt(1, idCustomer);
            ps.setInt(2, idMobil);
            ps.setDate(3, new java.sql.Date(dcSewa.getDate().getTime()));
            ps.setDate(4, new java.sql.Date(dcKembali.getDate().getTime()));
            ps.setInt(5, Integer.parseInt(txtHari.getText()));
            ps.setInt(6, Integer.parseInt(txtBayar.getText()));
            ps.executeUpdate();

            String sqlMobil = "UPDATE mobil SET status='disewa' WHERE id_mobil=?";
            PreparedStatement ps2 = conn.prepareStatement(sqlMobil);
            ps2.setInt(1, idMobil);
            ps2.executeUpdate();

            conn.commit();
            JOptionPane.showMessageDialog(this, "Rental berhasil disimpan");

            resetForm();
            loadMobil();
            loadRental();

        } catch (Exception e) {
            try { conn.rollback(); } catch (Exception ex) {}
            JOptionPane.showMessageDialog(this, e.getMessage());
        }
    }//GEN-LAST:event_btnSimpanActionPerformed

    private void btnResetActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnResetActionPerformed
        // TODO add your handling code here:
        resetForm();
    }//GEN-LAST:event_btnResetActionPerformed

    private void btnUpdateActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnUpdateActionPerformed
        // TODO add your handling code here:
        if (idRental == 0) return;

        try {
            conn.setAutoCommit(false);

            int idMobilBaru = Integer.parseInt(
                cmbMobil.getSelectedItem().toString().split(" - ")[0]
            );
            
            String cek = "SELECT status FROM mobil WHERE id_mobil=?";
            PreparedStatement cekPs = conn.prepareStatement(cek);
            cekPs.setInt(1, idMobilBaru);
            ResultSet cekRs = cekPs.executeQuery();

            if (cekRs.next()
                && !cekRs.getString("status").equals("tersedia")
                && idMobilBaru != idMobilLama) {

                JOptionPane.showMessageDialog(this, "Mobil sudah disewa!");
                conn.rollback();
                return;
            }

            // 🔥 Hitung ulang total berdasarkan mobil baru
            hitungTotalEdit();

            String sql = """
                UPDATE rental
                SET id_mobil = ?,
                    tanggal_kembali = ?,
                    total_hari = ?,
                    total_bayar = ?
                WHERE id_rental = ?
            """;

            PreparedStatement ps = conn.prepareStatement(sql);
            ps.setInt(1, idMobilBaru);
            ps.setDate(2, new java.sql.Date(dcKembali.getDate().getTime()));
            ps.setInt(3, Integer.parseInt(txtHari.getText()));
            ps.setInt(4, Integer.parseInt(txtBayar.getText()));
            ps.setInt(5, idRental);
            ps.executeUpdate();

            // 🔄 KEMBALIKAN STATUS MOBIL LAMA
            if (idMobilBaru != idMobilLama) {
                PreparedStatement ps1 = conn.prepareStatement(
                    "UPDATE mobil SET status='tersedia' WHERE id_mobil=?"
                );
                ps1.setInt(1, idMobilLama);
                ps1.executeUpdate();

                PreparedStatement ps2 = conn.prepareStatement(
                    "UPDATE mobil SET status='disewa' WHERE id_mobil=?"
                );
                ps2.setInt(1, idMobilBaru);
                ps2.executeUpdate();
            }

            conn.commit();

            JOptionPane.showMessageDialog(this,
                "Rental berhasil diupdate & harga otomatis menyesuaikan");

            resetForm();
            loadMobil();
            loadRental();

        } catch (Exception e) {
            try { conn.rollback(); } catch (Exception ex) {}
            JOptionPane.showMessageDialog(this, e.getMessage());
        }
    }//GEN-LAST:event_btnUpdateActionPerformed

    private void tblRentalMouseClicked(java.awt.event.MouseEvent evt) {//GEN-FIRST:event_tblRentalMouseClicked
        // TODO add your handling code here:
        int row = tblRental.getSelectedRow();
        if (row < 0) return;
        
        isLoading = true;
        isEdit = true; // 🔥 MODE EDIT

        idRental = Integer.parseInt(tblRental.getValueAt(row, 0).toString());

        try {
            String sql = """
                SELECT id_customer, id_mobil, tanggal_sewa, tanggal_kembali
                FROM rental
                WHERE id_rental = ?
            """;

            PreparedStatement ps = conn.prepareStatement(sql);
            ps.setInt(1, idRental);
            ResultSet rs = ps.executeQuery();

            if (rs.next()) {
                idMobilLama = rs.getInt("id_mobil"); // ← WAJIB
                
                loadMobilEdit(rs.getInt("id_mobil"));
                selectComboById(cmbMobil, rs.getInt("id_mobil"));
                selectComboById(cmbCustomer, rs.getInt("id_customer"));

                dcSewa.setDate(rs.getDate("tanggal_sewa"));
                dcKembali.setDate(rs.getDate("tanggal_kembali"));
            }

        } catch (Exception e) {
            JOptionPane.showMessageDialog(this, e.getMessage());
        }

        isLoading = false;

        hitungTotalEdit();

        cmbCustomer.setEnabled(false);
        dcSewa.setEnabled(false);

        btnSimpan.setEnabled(false);
        btnUpdate.setEnabled(true);
    }//GEN-LAST:event_tblRentalMouseClicked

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
        } catch (ClassNotFoundException ex) {
            java.util.logging.Logger.getLogger(FormRental.class.getName()).log(java.util.logging.Level.SEVERE, null, ex);
        } catch (InstantiationException ex) {
            java.util.logging.Logger.getLogger(FormRental.class.getName()).log(java.util.logging.Level.SEVERE, null, ex);
        } catch (IllegalAccessException ex) {
            java.util.logging.Logger.getLogger(FormRental.class.getName()).log(java.util.logging.Level.SEVERE, null, ex);
        } catch (javax.swing.UnsupportedLookAndFeelException ex) {
            java.util.logging.Logger.getLogger(FormRental.class.getName()).log(java.util.logging.Level.SEVERE, null, ex);
        }
        //</editor-fold>

        /* Create and display the form */
        java.awt.EventQueue.invokeLater(new Runnable() {
            public void run() {
                new FormRental().setVisible(true);
            }
        });
    }

    // Variables declaration - do not modify//GEN-BEGIN:variables
    private javax.swing.JButton btnReset;
    private javax.swing.JButton btnSimpan;
    private javax.swing.JButton btnUpdate;
    private javax.swing.JComboBox<String> cmbCustomer;
    private javax.swing.JComboBox<String> cmbMobil;
    private com.toedter.calendar.JDateChooser dcKembali;
    private com.toedter.calendar.JDateChooser dcSewa;
    private javax.swing.JLabel jLabel1;
    private javax.swing.JLabel jLabel2;
    private javax.swing.JLabel jLabel3;
    private javax.swing.JLabel jLabel4;
    private javax.swing.JLabel jLabel5;
    private javax.swing.JLabel jLabel6;
    private javax.swing.JLabel jLabel7;
    private javax.swing.JPanel jPanel1;
    private javax.swing.JPanel jPanel2;
    private javax.swing.JPanel jPanel3;
    private javax.swing.JPanel jPanel4;
    private javax.swing.JScrollPane jScrollPane1;
    private java.awt.PopupMenu popupMenu1;
    private javax.swing.JTable tblRental;
    private javax.swing.JTextField txtBayar;
    private javax.swing.JTextField txtHari;
    // End of variables declaration//GEN-END:variables
}
