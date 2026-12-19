package dev.pedro.gastos.categories;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import dev.pedro.gastos.shared.FieldValidationException;
import dev.pedro.gastos.shared.NotFoundException;
import dev.pedro.gastos.transactions.RecurrenceRepository;
import dev.pedro.gastos.transactions.TransactionRepository;
import dev.pedro.gastos.transactions.TransactionType;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;
import org.springframework.dao.DataIntegrityViolationException;

class CategoryServiceTest {

    private final CategoryRepository repository = Mockito.mock(CategoryRepository.class);
    private final TransactionRepository transactions = Mockito.mock(TransactionRepository.class);
    private final RecurrenceRepository recurrences = Mockito.mock(RecurrenceRepository.class);
    private final CategoryService service = new CategoryService(repository, transactions, recurrences);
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

    private Category pet() {
        var pet = new Category(userId, TransactionType.EXPENSE, "Pet", "#ff8800");
        when(repository.findByIdAndUserId(pet.getId(), userId)).thenReturn(Optional.of(pet));
        return pet;
    }

    @Test
    @DisplayName("CAT-09: edita nome e cor da categoria própria")
    void cat09_editaNomeECor() {
        var pet = pet();
        when(repository.saveAndFlush(pet)).thenReturn(pet);

        var updated = service.update(userId, pet.getId(), new UpdateCategoryRequest(" Cachorro ", "#00AA00"));

        assertThat(updated.getName()).isEqualTo("Cachorro");
        assertThat(updated.getColor()).isEqualTo("#00aa00");
        assertThat(updated.getType()).isEqualTo(TransactionType.EXPENSE);
    }

    @Test
    @DisplayName("CAT-10: rejeita renomear para nome que já existe no mesmo tipo")
    void cat10_rejeitaNomeRepetidoAoEditar() {
        var pet = pet();
        when(repository.existsVisibleByNameExcept(userId, TransactionType.EXPENSE, "Comida", pet.getId()))
                .thenReturn(true);

        assertThatThrownBy(() -> service.update(userId, pet.getId(), new UpdateCategoryRequest("Comida", "#000000")))
                .isInstanceOf(FieldValidationException.class)
                .hasMessage("Já existe uma categoria com esse nome");
        assertThat(pet.getName()).isEqualTo("Pet");
        verify(repository, never()).saveAndFlush(any());
    }

    @Test
    @DisplayName("CAT-11: excluir move os lançamentos para Outros do mesmo tipo e apaga a categoria")
    void cat11_excluiMovendoParaOutros() {
        var pet = pet();
        var outros = new Category(null, TransactionType.EXPENSE, "Outros", "#a1a1aa");
        when(repository.getReferenceById(CategoryService.OTHER_EXPENSE)).thenReturn(outros);

        service.delete(userId, pet.getId());

        verify(transactions).moveCategory(pet, outros);
        verify(repository).delete(pet);
    }

    @Test
    @DisplayName("REC-17: categoria excluída manda as séries recorrentes para Outros")
    void rec17_moveSeriesParaOutros() {
        var pet = pet();
        var outros = new Category(null, TransactionType.EXPENSE, "Outros", "#a1a1aa");
        when(repository.getReferenceById(CategoryService.OTHER_EXPENSE)).thenReturn(outros);

        service.delete(userId, pet.getId());

        verify(recurrences).moveCategory(pet, outros);
    }

    @Test
    @DisplayName("CAT-11: categoria de entrada excluída manda os lançamentos para Outros de entrada")
    void cat11_entradaVaiParaOutrosDeEntrada() {
        var bonus = new Category(userId, TransactionType.INCOME, "Bônus", "#00ff00");
        when(repository.findByIdAndUserId(bonus.getId(), userId)).thenReturn(Optional.of(bonus));

        service.delete(userId, bonus.getId());

        verify(repository).getReferenceById(CategoryService.OTHER_INCOME);
    }

    @Test
    @DisplayName("CAT-12: categoria padrão ou de outro usuário não pode ser editada nem excluída")
    void cat12_naoAlteraCategoriaAlheia() {
        var id = UUID.randomUUID();
        when(repository.findByIdAndUserId(id, userId)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.update(userId, id, new UpdateCategoryRequest("X", "#000000")))
                .isInstanceOf(NotFoundException.class);
        assertThatThrownBy(() -> service.delete(userId, id)).isInstanceOf(NotFoundException.class);
        verify(transactions, never()).moveCategory(any(), any());
        verify(repository, never()).delete(any());
    }
}
