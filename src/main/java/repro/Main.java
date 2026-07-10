package repro;

import org.hibernate.boot.MetadataSources;
import org.hibernate.boot.registry.StandardServiceRegistry;
import org.hibernate.boot.registry.StandardServiceRegistryBuilder;

/**
 * Building the boot metadata for {@link ReproEntity} throws
 * IndexOutOfBoundsException from hibernate-models' MapValueSwitch, which reads
 * type-argument index 1 of the property's raw Map supertype unconditionally.
 */
public class Main {
    public static void main(String[] args) {
        StandardServiceRegistry registry = new StandardServiceRegistryBuilder()
                .applySetting("hibernate.connection.url", "jdbc:h2:mem:repro")
                .applySetting("hibernate.connection.driver_class", "org.h2.Driver")
                .applySetting("hibernate.dialect", "org.hibernate.dialect.H2Dialect")
                .applySetting("hibernate.hbm2ddl.auto", "none")
                .build();
        try {
            new MetadataSources(registry)
                    .addAnnotatedClass(ReproEntity.class)
                    .buildMetadata();
            System.out.println("SUCCESS: metadata built — bug NOT reproduced (fixed?).");
        } finally {
            StandardServiceRegistryBuilder.destroy(registry);
        }
    }
}
