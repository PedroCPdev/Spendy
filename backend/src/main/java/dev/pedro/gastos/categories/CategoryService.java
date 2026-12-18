package dev.pedro.gastos.categories;

import dev.pedro.gastos.shared.FieldValidationException;
import java.util.List;
import java.util.Locale;
import java.util.UUID;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class CategoryService {

    private static final String DUPLICATE = "Já existe uma categoria com esse nome";

    private final CategoryRepository categories;

    public CategoryService(CategoryRepository categories) {
        this.categories = categories;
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
        try {
            return categories.saveAndFlush(category);
        } catch (DataIntegrityViolationException e) {
            // Criação simultânea com o mesmo nome: o índice único decide.
            throw new FieldValidationException("name", DUPLICATE);
        }
    }

    /** Categoria padrão ou do próprio usuário; qualquer outra é tratada como inexistente. */
    @Transactional(readOnly = true)
    public Category visible(UUID userId, UUID categoryId) {
        return categories
                .findVisibleById(categoryId, userId)
                .orElseThrow(() -> new FieldValidationException("categoryId", "Categoria inválida"));
    }
}
