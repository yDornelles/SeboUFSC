package br.ufsc.sebo.dominio.entidades.proposta;

import br.ufsc.sebo.dominio.entidades.Usuario;
import br.ufsc.sebo.dominio.entidades.item.OpcaoNegocio;
import br.ufsc.sebo.dominio.entidades.item.StatusItem;

// Estado inicial da proposta.
public class AguardandoConfirmacaoState implements EstadoProposta {

    // registrarAceite: [faltam aceites] permanece; [todos aceitaram] vai para Confirmada.
    @Override
    public void aceitar(Proposta proposta, Usuario usuario) {
        boolean participante = proposta.getParticipantes().stream()
            .anyMatch(p -> p.getId().equals(usuario.getId()));
        if (!participante) {
            throw new IllegalArgumentException("Você não faz parte desta proposta.");
        }

        // Item indisponível cancela a proposta (Cancelada).
        boolean todosDisponiveis = proposta.getItens().stream()
            .allMatch(i -> i.getStatus() == StatusItem.DISPONIVEL);
        if (!todosDisponiveis) {
            proposta.setEstado(new CanceladaState());
            proposta.notificarObservadores();
            throw new IllegalArgumentException("Um dos itens desta proposta não está mais disponível. A proposta foi cancelada.");
        }

        // Revalida a opção de negócio: o dono pode ter editado o item.
        if (proposta.ehVenda()) {

            boolean vendavel = proposta.getItens().stream()
                .allMatch(i -> i.getOpcaoNegocio() != OpcaoNegocio.SO_TROCA);
            if (!vendavel) {
                proposta.setEstado(new CanceladaState());
                proposta.notificarObservadores();
                throw new IllegalArgumentException("Este item agora é só para troca e não pode mais ser comprado. A proposta foi cancelada.");
            }
        } else {

            boolean todosTrocaveis = proposta.getItens().stream()
                .allMatch(i -> i.getOpcaoNegocio() != OpcaoNegocio.SO_VENDA);
            if (!todosTrocaveis) {
                proposta.setEstado(new CanceladaState());
                proposta.notificarObservadores();
                throw new IllegalArgumentException("Um dos itens desta proposta agora é só para venda e não pode mais ser trocado. A proposta foi cancelada.");
            }
        }

        // Ao completar os aceites: Confirmada e itens Disponivel -> ReservadoPara(Troca/Venda).
        proposta.registrarAceite(usuario);

        if (proposta.verificarAceites()) {
            proposta.setEstado(new ConfirmadaState());
            StatusItem reserva = proposta.ehVenda() ? StatusItem.RESERVADO_PARA_VENDA : StatusItem.RESERVADO_PARA_TROCA;
            proposta.getItens().forEach(i -> i.setStatus(reserva));
            proposta.notificarObservadores();
        }
    }

    // recusarProposta(): vai para Cancelada.
    @Override
    public void recusar(Proposta proposta, Usuario usuario) {
        boolean participante = proposta.getParticipantes().stream()
            .anyMatch(p -> p.getId().equals(usuario.getId()));
        if (!participante) {
            throw new IllegalArgumentException("Você não faz parte desta proposta.");
        }

        proposta.setEstado(new CanceladaState());
        proposta.notificarObservadores();
    }

    @Override
    public StatusProposta getStatusEnum() {
        return StatusProposta.AGUARDANDO_CONFIRMACAO;
    }
}