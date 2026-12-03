package test;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;

import java.io.Serializable;
import java.util.Objects;

@Embeddable
@Entity
@Table(name = "EJEMPLAR")
public class EjemplarId implements Serializable {
    @Column(name = "ISBN")
    private String isbn;

    @Column(name = "nro_ejemplar")
    private int nroEjemplar;

    public EjemplarId(String isbn, int nro_ejemplar){

        this.isbn = isbn;
        this.nroEjemplar = nro_ejemplar;
    }

    public EjemplarId(){

    }

    public int getNroEjemplar() {
        return nroEjemplar;
    }

    public String getIsbn() {
        return isbn;
    }

    @Override
    public boolean equals(Object o) {
        if (o == null || getClass() != o.getClass()) return false;
        EjemplarId that = (EjemplarId) o;
        return nroEjemplar == that.nroEjemplar && Objects.equals(isbn, that.isbn);
    }

    @Override
    public int hashCode() {
        return Objects.hash(isbn, nroEjemplar);
    }
}
