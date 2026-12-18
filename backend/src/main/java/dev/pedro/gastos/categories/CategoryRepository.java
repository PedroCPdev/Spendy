package dev.pedro.gastos.categories;

import dev.pedro.gastos.transactions.TransactionType;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface CategoryRepository extends JpaRepository<Category, UUID> {

    /** Padrão primeiro, depois as do usuário; dentro de cada grupo, por tipo e nome. */
    @Query("""
            select c from Category c
            where c.userId is null or c.userId = :userId
            order by case when c.userId is null then 0 else 1 end, c.type, c.name
            """)
    List<Category> findVisible(@Param("userId") UUID userId);

    @Query("select c from Category c where c.id = :id and (c.userId is null or c.userId = :userId)")
    Optional<Category> findVisibleById(@Param("id") UUID id, @Param("userId") UUID userId);

    @Query("""
            select count(c) > 0 from Category c
            where (c.userId is null or c.userId = :userId) and c.type = :type and lower(c.name) = lower(:name)
            """)
    boolean existsVisibleByName(
            @Param("userId") UUID userId, @Param("type") TransactionType type, @Param("name") String name);

    /** Mesma regra de nome único, ignorando a própria categoria (usada ao renomear). */
    @Query("""
            select count(c) > 0 from Category c
            where (c.userId is null or c.userId = :userId) and c.type = :type and lower(c.name) = lower(:name)
              and c.id <> :exceptId
            """)
    boolean existsVisibleByNameExcept(
            @Param("userId") UUID userId,
            @Param("type") TransactionType type,
            @Param("name") String name,
            @Param("exceptId") UUID exceptId);

    /** Só categorias do próprio usuário: as padrão têm userId nulo e nunca casam. */
    Optional<Category> findByIdAndUserId(UUID id, UUID userId);
}
