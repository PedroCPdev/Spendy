package dev.pedro.gastos.categories;

import dev.pedro.gastos.shared.FieldValidationException;
import dev.pedro.gastos.shared.NotFoundException;
import dev.pedro.gastos.transactions.RecurrenceRepository;
import dev.pedro.gastos.transactions.TransactionRepository;
import dev.pedro.gastos.transactions.TransactionType;
import java.util.List;
import java.util.Locale;
import java.util.UUID;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class CategoryService {

    private static final String DUPLICATE = "Já existe uma categoria com esse nome";
    private static final String NOT_FOUND = "Categoria não encontrada";

    /** Categorias padrão "Outros" da migração V2: recebem os lançamentos de uma categoria excluída. */
    static final UUID OTHER_EXPENSE = UUID.fromString("00000000-0000-0000-0000-000000000109");

    static final UUID OTHER_INCOME = UUID.fromString("00000000-0000-0000-0000-000000000205");

    private final CategoryRepository categories;
    private final TransactionRepository transactions;
    private final RecurrenceRepository recurrences;

    public CategoryService(
            CategoryRepository categories, TransactionRepository transactions, RecurrenceRepository recurrences) {
        this.categories = categories;
        this.transactions = transactions;
        this.recurrences = recurrences;
    }

    @Transactional(readOnly = true)
    public List<Category> list(UUID userId) {
        return categories.findVisible(userId);
    }

    @Transactional
    public Category create(UUID userId, CreateCategoryRequest request) {
        var name = request.name().trim();
        if (categories.existsVisibleByName(userId, request.type(), name)) {
            throw new FieldValidationException("name", DUPLICATE);
        }
        var category =
                new Category(userId, request.type(), name, request.color().toLowerCase(Locale.ROOT));
        return saveUnique(category);
    }

    @Transactional
    public Category update(UUID userId, UUID id, UpdateCategoryRequest request) {
        var category = owned(userId, id);
        var name = request.name().trim();
        if (categories.existsVisibleByNameExcept(userId, category.getType(), name, id)) {
            throw new FieldValidationException("name", DUPLICATE);
        }
        category.rename(name, request.color().toLowerCase(Locale.ROOT));
        return saveUnique(category);
    }

    @Transactional
    public void delete(UUID userId, UUID id) {
        var category = owned(userId, id);
        var fallback = categories.getReferenceById(
                category.getType() == TransactionType.EXPENSE ? OTHER_EXPENSE : OTHER_INCOME);
        transactions.moveCategory(category, fallback);
        recurrences.moveCategory(category, fallback);
        categories.delete(category);
    }

    /** Categoria padrão ou do próprio usuário; qualquer outra é tratada como inexistente. */
    @Transactional(readOnly = true)
    public Category visible(UUID userId, UUID categoryId) {
        return categories
                .findVisibleById(categoryId, userId)
                .orElseThrow(() -> new FieldValidationException("categoryId", "Categoria inválida"));
    }

    /** Só a dona altera: padrão e de outro usuário respondem 404, igual a uma inexistente. */
    private Category owned(UUID userId, UUID id) {
        return categories.findByIdAndUserId(id, userId).orElseThrow(() -> new NotFoundException(NOT_FOUND));
    }

    private Category saveUnique(Category category) {
        try {
            return categories.saveAndFlush(category);
        } catch (DataIntegrityViolationException e) {
            // Gravação simultânea com o mesmo nome: o índice único decide.
            throw new FieldValidationException("name", DUPLICATE);
        }
    }
}
