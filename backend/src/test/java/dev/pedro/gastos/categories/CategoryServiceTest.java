package dev.pedro.gastos.categories;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import dev.pedro.gastos.shared.FieldValidationException;
import dev.pedro.gastos.transactions.TransactionType;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;
import org.springframework.dao.DataIntegrityViolationException;

class CategoryServiceTest {

    private final CategoryRepository repository = Mockito.mock(CategoryRepository.class);
    private final CategoryService service = new CategoryService(repository);
    private final UUID userId = UUID.randomUUID();

    @Test
    @DisplayName("CAT-01: cria categoria do usuário com nome sem espaços e cor minúscula")
    void cat01_criaCategoria() {
        when(repository.saveAndFlush(any(Category.class))).thenAnswer(inv -> inv.getArgument(0));

        var created = service.create(userId, new CreateCategoryRequest(TransactionType.EXPENSE, " Pet ", "#FF8800"));

        assertThat(created.getUserId()).isEqualTo(userId);
        assertThat(created.getName()).isEqualTo("Pet");
        assertThat(created.getColor()).isEqualTo("#ff8800");
        assertThat(created.isCustom()).isTrue();
    }

    @Test
    @DisplayName("CAT-02: rejeita nome que já existe para o usuário")
    void cat02_rejeitaNomeDuplicado() {
        when(repository.existsVisibleByName(userId, TransactionType.EXPENSE, "comida"))
                .thenReturn(true);

        assertThatThrownBy(() ->
                        service.create(userId, new CreateCategoryRequest(TransactionType.EXPENSE, "comida", "#000000")))
                .isInstanceOf(FieldValidationException.class)
                .hasMessage("Já existe uma categoria com esse nome");
        verify(repository, never()).saveAndFlush(any());
    }

    @Test
    @DisplayName("CAT-02: criação simultânea que bate no índice único vira nome duplicado")
    void cat02_corridaViraNomeDuplicado() {
        when(repository.saveAndFlush(any(Category.class))).thenThrow(new DataIntegrityViolationException("unique"));

        assertThatThrownBy(() ->
                        service.create(userId, new CreateCategoryRequest(TransactionType.EXPENSE, "Pet", "#000000")))
                .isInstanceOf(FieldValidationException.class)
                .extracting("field")
                .isEqualTo("name");
    }

    @Test
    @DisplayName("CAT-04: categoria não visível ao usuário é inválida")
    void cat04_categoriaInvisivelEhInvalida() {
        var id = UUID.randomUUID();
        when(repository.findVisibleById(id, userId)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.visible(userId, id))
                .isInstanceOf(FieldValidationException.class)
                .extracting("field")
                .isEqualTo("categoryId");
    }
}
