package test;

import jakarta.persistence.EmbeddedId;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import org.hibernate.HibernateException;
import org.hibernate.Session;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.List;
import java.util.Scanner;

@Entity
@Table(name = "EJEMPLAR")
public class Ejemplar {

    static final String DISPONIBLE = "Disponible";
    static final String PRESTADO = "Prestado";

    @EmbeddedId
    private EjemplarId id;
    private String estado;

    public Ejemplar(String isbn, int nroEjemplar, String estado) {
        this.id = new EjemplarId(isbn, nroEjemplar);
        this.estado = estado;
    }

    public Ejemplar() { }

    public String getIsbn() {
        return id.getIsbn();
    }

    public int getNroEjemplar() {
        return id.getNroEjemplar();
    }

    public String getEstado() {
        return estado;
    }

    public void setEstado(String estado) {
        this.estado = estado;
    }

    public static void agregar(Scanner sc) {
        String isbn = Main.leerTexto(sc, "ISBN del libro: ");

        try {
            Libro libro = Libro.buscarPorIsbn(isbn);

            if (libro == null) {
                System.out.println("No se encontró un libro con ese ISBN.");
                return;
            }

            int nroEjemplar = Main.leerEntero(sc, "Número de ejemplar: ");

            if (nroEjemplar <= 0) {
                System.out.println("El número de ejemplar debe ser mayor a 0.");
                return;
            }

            if (buscar(isbn, nroEjemplar) != null) {
                System.out.println("Ya existe el ejemplar " + nroEjemplar + " de \"" + libro.getTitulo() + "\".");
                return;
            }
                Ejemplar nuevoEjemplar = new Ejemplar(isbn, nroEjemplar, DISPONIBLE);
        try (Session session = HibernateUtil.getSessionFactory().openSession()) {
            session.beginTransaction();
            session.persist(nuevoEjemplar);
            session.getTransaction().commit();
            System.out.println("Ejemplar agregado correctamente.");
        }
    } catch (HibernateException e) {
        System.out.println("Error al agregar el ejemplar: " + e.getMessage());
    }
}

    public static void listarPorLibro(Scanner sc) {
        String isbn = Main.leerTexto(sc, "ISBN del libro: ");

        try {
            Libro libro = Libro.buscarPorIsbn(isbn);

            if (libro == null) {
                System.out.println("No se encontró un libro con ese ISBN.");
                return;
            }

            try (Session session = HibernateUtil.getSessionFactory().openSession()) {

                List<Ejemplar> listado = session.createQuery("FROM Ejemplar WHERE id.isbn = :isbn", Ejemplar.class).setParameter("isbn", isbn).getResultList();

                System.out.println("\nLibro: " + libro.getTitulo() + "\n");
                System.out.printf("%-13s%s%n", "Ejemplar", "Estado");
                System.out.println("-------------------------");

                for (Ejemplar ejemplar : listado) {
                    System.out.printf("%-13d%s%n",
                            ejemplar.getNroEjemplar(),
                            ejemplar.getEstado());
                }

                if (listado.isEmpty()) {
                    System.out.println("El libro no tiene ejemplares registrados.");
                }
            }
        } catch (HibernateException e) {
            System.out.println("Error al listar los ejemplares: " + e.getMessage());
        }
    }

    public static void modificarEstado(Scanner sc) {
        String isbn = Main.leerTexto(sc, "ISBN del libro: ");
        int nroEjemplar = Main.leerEntero(sc, "Número de ejemplar: ");

        try {
            Ejemplar ejemplar = buscar(isbn, nroEjemplar);

            if (ejemplar == null) {
                System.out.println("No se encontró ese ejemplar.");
                return;
            }

            System.out.println("Estado actual: " + ejemplar.getEstado());
            System.out.println("1. " + DISPONIBLE);
            System.out.println("2. " + PRESTADO);

            int opcion = Main.leerEntero(sc, "Seleccione el nuevo estado: ");
            String nuevoEstado;

            switch (opcion) {
                case 1:
                    nuevoEstado = DISPONIBLE;
                    break;
                case 2:
                    nuevoEstado = PRESTADO;
                    break;
                default:
                    System.out.println("Opción inválida.");
                    return;
            }

            if (nuevoEstado.equals(ejemplar.getEstado())) {
                System.out.println("El ejemplar ya está en estado " + nuevoEstado + ".");
                return;
            }

            ejemplar.setEstado(nuevoEstado);

            try(Session session = HibernateUtil.getSessionFactory().openSession()){
                session.beginTransaction();
                session.merge(ejemplar);
                session.getTransaction().commit();
                System.out.println("Estado modificado correctamente");

            }
        } catch (HibernateException e) {
            System.out.println("Error al modificar el estado: " + e.getMessage());
        }
    }

    public static Ejemplar buscar(String isbn, int nroEjemplar) {

        try (Session session = HibernateUtil.getSessionFactory().openSession()) {
            return session.get(Ejemplar.class, new EjemplarId(isbn, nroEjemplar));
        }
    }

    public static Ejemplar buscar(Connection conexion, String isbn, int nroEjemplar) throws SQLException {
        String sql = "SELECT * FROM EJEMPLAR WHERE ISBN = ? AND nro_ejemplar = ?";

        try (PreparedStatement instruccion = conexion.prepareStatement(sql)) {
            instruccion.setString(1, isbn);
            instruccion.setInt(2, nroEjemplar);

            try (ResultSet conjuntoResultados = instruccion.executeQuery()) {
                if (conjuntoResultados.next()) {
                    return new Ejemplar(conjuntoResultados.getString("ISBN"),
                            conjuntoResultados.getInt("nro_ejemplar"),
                            conjuntoResultados.getString("estado"));
                }
            }
        }

        return null;
    }
}
