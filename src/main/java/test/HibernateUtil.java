package test;

import org.hibernate.SessionFactory;
import org.hibernate.boot.Metadata;
import org.hibernate.boot.MetadataSources;
import org.hibernate.boot.registry.StandardServiceRegistry;
import org.hibernate.boot.registry.StandardServiceRegistryBuilder;
import org.hibernate.HibernateException;
public class HibernateUtil {
    private static final SessionFactory sessionFactory;
    static {
        try {
            StandardServiceRegistry ssr = new
                    StandardServiceRegistryBuilder().configure("hibernate.cfg.xml").build();
            Metadata meta = new
                    MetadataSources(ssr).getMetadataBuilder().build();
            sessionFactory = meta.getSessionFactoryBuilder().build();
        } catch (HibernateException ex) {
            System.err.println("Error al crear la conf de hibernate: " +
                    ex.getMessage());
            throw new ExceptionInInitializerError();
        }
    }
    public static SessionFactory getSessionFactory() {
        return sessionFactory;
    }
}