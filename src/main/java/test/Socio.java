package test;

import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.LocalDate;
import java.util.List;
import java.util.Scanner;

import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import jakarta.persistence.Id;
import jakarta.persistence.Column;
import org.hibernate.Session;
import org.hibernate.HibernateException;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;

@Entity
@Table(name = "SOCIO")
public class Socio {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name= "id_socio")
    private int idSocio;
    private String nombre;
    @Column(name = "DNI")
    private String dni;
    private String telefono;
    @Column(name = "fecha_alta")
    private LocalDate fechaAlta;

    public Socio() { }

    public Socio(int idSocio, String nombre, String dni, String telefono, LocalDate fechaAlta) {
        this.idSocio = idSocio;
        this.nombre = nombre;
        this.dni = dni;
        this.telefono = telefono;
        this.fechaAlta = fechaAlta;
    }

    public Socio(String nombre, String dni, String telefono, LocalDate fechaAlta) {
        this.nombre = nombre;
        this.dni = dni;
        this.telefono = telefono;
        this.fechaAlta = fechaAlta;
    }

    public int getIdSocio() {
        return idSocio;
    }

    public String getNombre() {
        return nombre;
    }

    public String getDni() {
        return dni;
    }

    public String getTelefono() {
        return telefono;
    }

    public LocalDate getFechaAlta() {
        return fechaAlta;
    }

    public void setTelefono(String telefono) {
        this.telefono = telefono;
    }

    public void setNombre(String nombre) {
        this.nombre = nombre;
    }

    @Override
    public String toString() {
        return "ID: " + idSocio +
                "\nNombre: " + nombre +
                "\nDNI: " + dni +
                "\nTeléfono: " + telefono +
                "\nFecha de alta: " + fechaAlta.format(Main.FORMATO_FECHA);
    }

    public static void agregar(Scanner sc) {
        String dni = Main.leerTexto(sc, "DNI: ");

        try {
            if (buscarPorDni(dni) != null) {
                System.out.println("Ya existe un socio con ese DNI.");
                return;
            }

            String nombre = Main.leerTexto(sc, "Nombre: ");
            String telefono = Main.leerTexto(sc, "Teléfono: ");
            LocalDate fechaAlta = Main.leerFecha(sc, "Fecha de alta (dd/mm/aaaa): ");

            Socio nuevoSocio = new Socio(nombre, dni, telefono, fechaAlta);

            try (Session session = HibernateUtil.getSessionFactory().openSession()) {

                session.beginTransaction();
                session.persist(nuevoSocio);
                session.getTransaction().commit();
                System.out.println("Socio agregado correctamente con ID " + nuevoSocio.getIdSocio() + ".");
            }
        } catch (HibernateException e) {
            System.out.println("Error al agregar el socio: " + e.getMessage());
        }
    }

    public static void listar() {

        try (Session session = HibernateUtil.getSessionFactory().openSession()) {

            List<Socio> listado = session.createQuery("FROM Socio", Socio.class).getResultList();

            System.out.printf("%n%-6s%-20s%-11s%s%n", "ID", "NOMBRE", "DNI", "TELÉFONO");
            System.out.println("---------------------------------------------------------");

            for (Socio socio : listado) {
                System.out.printf("%-6d%-20s%-11s%s%n",
                        socio.getIdSocio(),
                        socio.getNombre(),
                        socio.getDni(),
                        socio.getTelefono());
            }
        } catch (HibernateException e) {
            System.out.println("Error al listar los socios: " + e.getMessage());
        }
    }

    public static void buscar(Scanner sc) {
        String dni = Main.leerTexto(sc, "Ingrese el DNI: ");

        try {
            Socio socio = buscarPorDni(dni);

            if (socio == null) {
                System.out.println("No se encontró un socio con ese DNI.");
            } else {
                System.out.println("\n" + socio);
            }
        } catch (HibernateException e) {
            System.out.println("Error al buscar el socio: " + e.getMessage());
        }
    }

    public static void modificar(Scanner sc) {
        String dni = Main.leerTexto(sc, "Ingrese el DNI del socio a modificar: ");

        try {
            Socio socio = buscarPorDni(dni);

            if (socio == null) {
                System.out.println("No se encontró un socio con ese DNI.");
                return;
            }

            System.out.println("\nDatos actuales:\n" + socio);
            System.out.println("\nIngrese los nuevos datos:");

            String nombre = Main.leerTexto(sc, "Nombre: ");
            String telefono = Main.leerTexto(sc, "Teléfono: ");

            socio.setNombre(nombre);
            socio.setTelefono(telefono);

            try (Session session = HibernateUtil.getSessionFactory().openSession()) {

                session.beginTransaction();
                session.merge(socio);
                session.getTransaction().commit();
                System.out.println("Socio modificado correctamente.");

            }
        }catch (HibernateException e) {
            System.out.println("Error al modificar el socio: " + e.getMessage());
        }
    }

    public static void eliminar(Scanner sc, Connection conexion) {
        int idSocio = Main.leerEntero(sc, "Ingrese el ID del socio a eliminar: ");

        try {
            Socio socio = buscarPorId(conexion, idSocio);

            if (socio == null) {
                System.out.println("No se encontró un socio con ese ID.");
                return;
            }

            if (contarPrestamos(conexion, idSocio) > 0) {
                System.out.println("No se puede eliminar a " + socio.getNombre() + " porque tiene préstamos registrados.");
                return;
            }

            String respuesta = Main.leerTexto(sc, "¿Está seguro de eliminar al socio \"" + socio.getNombre() + "\"? (S/N): ");

            if (!respuesta.equalsIgnoreCase("S")) {
                System.out.println("Operación cancelada.");
                return;
            }

            String sql = "DELETE FROM SOCIO WHERE id_socio = ?";

            try (PreparedStatement instruccion = conexion.prepareStatement(sql)) {
                instruccion.setInt(1, idSocio);

                int resultado = instruccion.executeUpdate();

                if (resultado == 1) {
                    System.out.println("Socio eliminado correctamente.");
                } else {
                    System.out.println("No se pudo eliminar el socio.");
                }
            }
        } catch (SQLException e) {
            System.out.println("Error al eliminar el socio: " + e.getMessage());
        }
    }

    private static int contarPrestamos(Connection conexion, int idSocio) throws SQLException {
        String sql = "SELECT COUNT(*) FROM PRESTAMO WHERE id_socio = ?";

        try (PreparedStatement instruccion = conexion.prepareStatement(sql)) {
            instruccion.setInt(1, idSocio);

            try (ResultSet conjuntoResultados = instruccion.executeQuery()) {
                conjuntoResultados.next();
                return conjuntoResultados.getInt(1);
            }
        }
    }

    public static Socio buscarPorDni(String dni){

        try (Session session = HibernateUtil.getSessionFactory().openSession()) {

            List<Socio> listado = session.createQuery("FROM Socio WHERE dni = :dni", Socio.class).setParameter("dni", dni).getResultList();

            if (listado.isEmpty()){
                return null;
            }else{
                return listado.get(0);
            }
        }

    }

    public static Socio buscarPorId(Connection conexion, int idSocio) throws SQLException {
        String sql = "SELECT * FROM SOCIO WHERE id_socio = ?";

        try (PreparedStatement instruccion = conexion.prepareStatement(sql)) {
            instruccion.setInt(1, idSocio);

            try (ResultSet conjuntoResultados = instruccion.executeQuery()) {
                if (conjuntoResultados.next()) {
                    return crearSocio(conjuntoResultados);
                }
            }
        }

        return null;
    }

    public static Socio buscarPorId(int idSocio){
        try (Session session = HibernateUtil.getSessionFactory().openSession()) {


            return session.get(Socio.class, idSocio);
        }
    }

    private static Socio crearSocio(ResultSet conjuntoResultados) throws SQLException {
        return new Socio(conjuntoResultados.getInt("id_socio"),
                conjuntoResultados.getString("nombre"),
                conjuntoResultados.getString("DNI"),
                conjuntoResultados.getString("telefono"),
                conjuntoResultados.getDate("fecha_alta").toLocalDate());
    }
}
