package test;

import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.LocalDate;
import java.util.Scanner;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.JoinColumns;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import org.hibernate.Session;


@Entity
@Table(name = "PRESTAMO")
public class Prestamo {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_prestamo")
    private int idPrestamo;

    @ManyToOne
    @JoinColumn(name = "id_socio")
    private Socio socio;

    // la clave de Ejemplar es compuesta, así que la relación usa las dos columnas
    @ManyToOne
    @JoinColumns({
            @JoinColumn(name = "ISBN", referencedColumnName = "ISBN"),
            @JoinColumn(name = "nro_ejemplar", referencedColumnName = "nro_ejemplar")
    })
    private Ejemplar ejemplar;

    @Column(name = "fecha_prestamo")
    private LocalDate fechaPrestamo;

    @Column(name = "fecha_devolucion_prevista")
    private LocalDate fechaDevolucionPrevista;

    @Column(name = "fecha_devolucion_real")
    private LocalDate fechaDevolucionReal;

    public Prestamo() { }

    public Prestamo(Socio socio, Ejemplar ejemplar, LocalDate fechaPrestamo, LocalDate fechaDevolucionPrevista) {
        this.socio = socio;
        this.ejemplar = ejemplar;
        this.fechaPrestamo = fechaPrestamo;
        this.fechaDevolucionPrevista = fechaDevolucionPrevista;
    }

    public int getIdPrestamo() {
        return idPrestamo;
    }

    public int getIdSocio() {
        return socio.getIdSocio();
    }

    public String getIsbn() {
        return ejemplar.getIsbn();
    }

    public int getNroEjemplar() {
        return ejemplar.getNroEjemplar();
    }

    public LocalDate getFechaPrestamo() {
        return fechaPrestamo;
    }

    public LocalDate getFechaDevolucionPrevista() {
        return fechaDevolucionPrevista;
    }

    public LocalDate getFechaDevolucionReal() {
        return fechaDevolucionReal;
    }

    public Socio getSocio() {
        return socio;
    }

    public Ejemplar getEjemplar() {
        return ejemplar;
    }

    public static void registrar(Scanner sc, Connection conexion) {
        try {
            int idSocio = Main.leerEntero(sc, "ID del socio: ");
            Socio socio = Socio.buscarPorId(conexion, idSocio);
            if (socio == null) {
                System.out.println("No se encontró un socio con ese ID.");
                return;
            }

            String isbn = Main.leerTexto(sc, "ISBN: ");
            Libro libro = Libro.buscarPorIsbn(conexion, isbn);
            if (libro == null) {
                System.out.println("No se encontró un libro con ese ISBN.");
                return;
            }

            int nroEjemplar = Main.leerEntero(sc, "Número de ejemplar: ");
            Ejemplar ejemplar = Ejemplar.buscar(conexion, isbn, nroEjemplar);
            if (ejemplar == null) {
                System.out.println("No se encontró ese ejemplar.");
                return;
            }
            if (!ejemplar.getEstado().equals(Ejemplar.DISPONIBLE)) {
                System.out.println("El ejemplar no está disponible (estado: " + ejemplar.getEstado() + ").");
                return;
            }

            LocalDate fechaPrestamo = Main.leerFecha(sc, "Fecha del préstamo (dd/mm/aaaa): ");
            LocalDate fechaPrevista = Main.leerFecha(sc, "Fecha prevista de devolución (dd/mm/aaaa): ");
            if (fechaPrevista.isBefore(fechaPrestamo)) {
                System.out.println("La fecha prevista de devolución no puede ser anterior a la del préstamo.");
                return;
            }

            String sqlPrestamo = "INSERT INTO PRESTAMO (id_socio, ISBN, nro_ejemplar, fecha_prestamo, fecha_devolucion_prevista) VALUES (?, ?, ?, ?, ?)";
            String sqlEjemplar = "UPDATE EJEMPLAR SET estado = ? WHERE ISBN = ? AND nro_ejemplar = ?";

            // transacción: el INSERT y el UPDATE se guardan juntos o no se guarda ninguno
            conexion.setAutoCommit(false);

            try (PreparedStatement insertarPrestamo = conexion.prepareStatement(sqlPrestamo, Statement.RETURN_GENERATED_KEYS);
                 PreparedStatement actualizarEjemplar = conexion.prepareStatement(sqlEjemplar)) {

                insertarPrestamo.setInt(1, idSocio);
                insertarPrestamo.setString(2, isbn);
                insertarPrestamo.setInt(3, nroEjemplar);
                insertarPrestamo.setDate(4, Date.valueOf(fechaPrestamo));
                insertarPrestamo.setDate(5, Date.valueOf(fechaPrevista));
                int filasPrestamo = insertarPrestamo.executeUpdate();

                actualizarEjemplar.setString(1, Ejemplar.PRESTADO);
                actualizarEjemplar.setString(2, isbn);
                actualizarEjemplar.setInt(3, nroEjemplar);
                int filasEjemplar = actualizarEjemplar.executeUpdate();

                if (filasPrestamo == 1 && filasEjemplar == 1) {
                    conexion.commit();
                    try (ResultSet claves = insertarPrestamo.getGeneratedKeys()) {
                        claves.next();
                        System.out.println("Préstamo registrado correctamente con ID " + claves.getInt(1) + ".");
                    }
                } else {
                    conexion.rollback();
                    System.out.println("No se pudo registrar el préstamo. No se guardó ningún cambio.");
                }
            } catch (SQLException e) {
                conexion.rollback();
                System.out.println("Error al registrar el préstamo. No se guardó ningún cambio: " + e.getMessage());
            } finally {
                conexion.setAutoCommit(true);
            }
        } catch (SQLException e) {
            System.out.println("Error al registrar el préstamo: " + e.getMessage());
        }
    }

    public static void registrarDevolucion(Scanner sc, Connection conexion) {
        int idPrestamo = Main.leerEntero(sc, "ID del préstamo: ");

        try {
            Prestamo prestamo = buscarPorId(idPrestamo);

            if (prestamo == null) {
                System.out.println("No se encontró un préstamo con ese ID.");
                return;
            }

            if (prestamo.getFechaDevolucionReal() != null) {
                System.out.println("Este préstamo ya fue devuelto el " + prestamo.getFechaDevolucionReal().format(Main.FORMATO_FECHA) + ".");
                return;
            }

            LocalDate hoy = LocalDate.now();

            String sqlPrestamo = "UPDATE PRESTAMO SET fecha_devolucion_real = ? WHERE id_prestamo = ?";
            String sqlEjemplar = "UPDATE EJEMPLAR SET estado = ? WHERE ISBN = ? AND nro_ejemplar = ?";

            // transacción: la fecha de devolución y el cambio de estado se guardan juntos o no se guarda ninguno
            conexion.setAutoCommit(false);

            try (PreparedStatement actualizarPrestamo = conexion.prepareStatement(sqlPrestamo);
                 PreparedStatement actualizarEjemplar = conexion.prepareStatement(sqlEjemplar)) {

                actualizarPrestamo.setDate(1, Date.valueOf(hoy));
                actualizarPrestamo.setInt(2, idPrestamo);
                int filasPrestamo = actualizarPrestamo.executeUpdate();

                actualizarEjemplar.setString(1, Ejemplar.DISPONIBLE);
                actualizarEjemplar.setString(2, prestamo.getIsbn());
                actualizarEjemplar.setInt(3, prestamo.getNroEjemplar());
                int filasEjemplar = actualizarEjemplar.executeUpdate();

                if (filasPrestamo == 1 && filasEjemplar == 1) {
                    conexion.commit();
                    System.out.println("Devolución registrada correctamente el " + hoy.format(Main.FORMATO_FECHA) + ".");
                } else {
                    conexion.rollback();
                    System.out.println("No se pudo registrar la devolución. No se guardó ningún cambio.");
                }
            } catch (SQLException e) {
                conexion.rollback();
                System.out.println("Error al registrar la devolución. No se guardó ningún cambio: " + e.getMessage());
            } finally {
                conexion.setAutoCommit(true);
            }
        } catch (SQLException e) {
            System.out.println("Error al registrar la devolución: " + e.getMessage());
        }
    }

    public static Prestamo buscarPorId(int idPrestamo) {
        try (Session session = HibernateUtil.getSessionFactory().openSession()) {
            return session.get(Prestamo.class, idPrestamo);
        }
    }

    public static void listar(Connection conexion) {
        String sql = "SELECT p.id_prestamo, s.nombre, l.titulo, p.fecha_prestamo " +
                "FROM PRESTAMO p " +
                "JOIN SOCIO s ON p.id_socio = s.id_socio " +
                "JOIN LIBRO l ON p.ISBN = l.ISBN " +
                "ORDER BY p.id_prestamo";

        try (PreparedStatement instruccion = conexion.prepareStatement(sql);
             ResultSet conjuntoResultados = instruccion.executeQuery()) {

            System.out.printf("%n%-5s%-20s%-30s%s%n", "ID", "SOCIO", "LIBRO", "F. PRÉSTAMO");
            System.out.println("-----------------------------------------------------------------------");

            while (conjuntoResultados.next()) {
                System.out.printf("%-5d%-20s%-30s%s%n",
                        conjuntoResultados.getInt("id_prestamo"),
                        conjuntoResultados.getString("nombre"),
                        conjuntoResultados.getString("titulo"),
                        conjuntoResultados.getDate("fecha_prestamo").toLocalDate().format(Main.FORMATO_FECHA));
            }
        } catch (SQLException e) {
            System.out.println("Error al listar los préstamos: " + e.getMessage());
        }
    }
}
