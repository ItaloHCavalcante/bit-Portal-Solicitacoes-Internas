package br.com.portal.solicitacao.service;

import br.com.portal.solicitacao.dto.MetricasDTO;
import br.com.portal.solicitacao.dto.SolicitacaoRequestDTO;
import br.com.portal.solicitacao.dto.SolicitacaoResponseDTO;
import br.com.portal.solicitacao.model.Categoria;
import br.com.portal.solicitacao.model.Solicitacao;
import br.com.portal.solicitacao.model.StatusSolicitacao;
import br.com.portal.solicitacao.repository.SolicitacaoRepository;
import br.com.portal.solicitacao.repository.SolicitacaoSpecification;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

@Service
@RequiredArgsConstructor
public class SolicitacaoService {

    private final SolicitacaoRepository repository;

    //Criar Solicitação
    @Transactional
    public SolicitacaoResponseDTO criar(SolicitacaoRequestDTO dto, Authentication auth) {
        Solicitacao solicitacao = new Solicitacao();
        solicitacao.setTitulo(dto.titulo());
        solicitacao.setDescricao(dto.descricao());
        solicitacao.setCategoria(dto.categoria());
        solicitacao.setStatus(StatusSolicitacao.ABERTO);
        solicitacao.setDataCriacao(LocalDateTime.now());

        if (auth != null && auth.isAuthenticated()) {
            solicitacao.setSolicitanteNome(auth.getName());
            solicitacao.setSolicitanteId((Long) auth.getCredentials());
        }

        Solicitacao salva = repository.save(solicitacao);
        return toDTO(salva);
    }

    // Listar todas as Solicitações
    @Transactional(readOnly = true)
    public List<SolicitacaoResponseDTO> listarTodas(Authentication auth) {
        if (podeConsultarTodas(auth)) {
            return repository.findAll().stream().map(this::toDTO).toList();
        }
        return repository.findAllBySolicitanteId((Long) auth.getCredentials()).stream().map(this::toDTO).toList();
    }

    // Buscar Solicitação por ID
    @Transactional(readOnly = true)
    public SolicitacaoResponseDTO buscarPorId(Long id, Authentication auth) {
        Solicitacao solicitacao = repository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Solicitação não encontrada"));

        //Se não for operador, e o dono for diferente de quem está pedindo = Acesso Negado
        if (!podeConsultarTodas(auth) && !auth.getCredentials().equals(solicitacao.getSolicitanteId())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Acesso negado. Você não pode visualizar esta solicitação.");
        }
        return toDTO(solicitacao);
    }

    //Listar Minhas Solicitações
    @Transactional(readOnly = true)
    public List<SolicitacaoResponseDTO> listarMinhas(Authentication auth) {
        if (auth == null || !auth.isAuthenticated()) return List.of();
        return repository.findAllBySolicitanteId((Long) auth.getCredentials())
                .stream().map(this::toDTO).toList();
    }

    //Busca Genérica
    @Transactional(readOnly = true)
    public List<SolicitacaoResponseDTO> buscarGenerica(String query, Authentication auth) {
        Long dono = podeConsultarTodas(auth) ? null : (Long) auth.getCredentials();

        if (query == null || query.isBlank()) {
            return dono == null
                    ? repository.findAll().stream().map(this::toDTO).toList()
                    : repository.findAllBySolicitanteId(dono).stream().map(this::toDTO).toList();
        }

        String termoTratado = query.trim();
        Long idBusca = null;

        if (termoTratado.matches("\\d+")) {
            try { idBusca = Long.parseLong(termoTratado); } catch (NumberFormatException ignored) {}
        }

        return repository.buscarPorIdOuTermo(idBusca, termoTratado, dono)
                .stream().map(this::toDTO).toList();
    }

    // Editar Solicitação
    @Transactional
    public SolicitacaoResponseDTO editar(Long id, SolicitacaoRequestDTO dto, Authentication auth) {
        Solicitacao solicitacao = repository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Solicitação não encontrada"));

        validarProprietarioEStatusAberto(solicitacao, auth, "editar");

        solicitacao.setTitulo(dto.titulo());
        solicitacao.setDescricao(dto.descricao());
        solicitacao.setCategoria(dto.categoria());

        return toDTO(repository.save(solicitacao));
    }

    // Excluir Solicitação
    @Transactional
    public void excluir(Long id, Authentication auth) {
        Solicitacao solicitacao = repository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Solicitação não encontrada"));

        validarProprietarioEStatusAberto(solicitacao, auth, "excluir");
        repository.delete(solicitacao);
    }

    public record Atualizacao(SolicitacaoResponseDTO pedido, Long usuarioId, boolean novaResposta) {}

    @Transactional
    public Atualizacao alterarStatus(Long id, StatusSolicitacao novoStatus, String resposta) {
        Solicitacao solicitacao = repository.buscarParaAtualizar(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Solicitação não encontrada"));
        if (novoStatus != solicitacao.getStatus()) {
            solicitacao.setDataConclusao(novoStatus == StatusSolicitacao.CONCLUIDO
                    ? LocalDateTime.now(java.time.ZoneOffset.UTC) : null);
        }
        solicitacao.setStatus(novoStatus);
        String anterior = solicitacao.getRespostaOperador();
        boolean nova = resposta != null && !resposta.isBlank()
                && (anterior == null || !resposta.strip().equals(anterior.strip()));
        if (resposta != null) solicitacao.setRespostaOperador(resposta.strip());
        return new Atualizacao(toDTO(solicitacao), solicitacao.getSolicitanteId(), nova);
    }

    @Transactional(readOnly = true)
    public Page<SolicitacaoResponseDTO> listarComFiltros(
            LocalDateTime dataInicio, LocalDateTime dataFim, Categoria categoria,
            StatusSolicitacao status, String texto, Pageable pageable, Authentication auth) {

        Long dono = podeConsultarTodas(auth) ? null : (Long) auth.getCredentials();
        Specification<Solicitacao> spec = SolicitacaoSpecification.comFiltros(dataInicio, dataFim, categoria, status, texto, dono);

        return repository.findAll(spec, pageable).map(this::toDTO);
    }

    // Métricas
    @Transactional(readOnly = true)
    public MetricasDTO obterMetricas(Authentication auth) {
        if (podeConsultarTodas(auth)) {
            return new MetricasDTO(
                    repository.count(),
                    repository.countByStatus(StatusSolicitacao.ABERTO),
                    repository.countByStatus(StatusSolicitacao.EM_ATENDIMENTO),
                    repository.countByStatus(StatusSolicitacao.CONCLUIDO)
            );
        } else {
            Long id = (Long) auth.getCredentials();
            return new MetricasDTO(
                    repository.countBySolicitanteId(id),
                    repository.countBySolicitanteIdAndStatus(id, StatusSolicitacao.ABERTO),
                    repository.countBySolicitanteIdAndStatus(id, StatusSolicitacao.EM_ATENDIMENTO),
                    repository.countBySolicitanteIdAndStatus(id, StatusSolicitacao.CONCLUIDO)
            );
        }
    }

    private boolean podeConsultarTodas(Authentication auth) {
        if (auth == null || !auth.isAuthenticated()) return false;
        return auth.getAuthorities().stream()
                .anyMatch(a -> a.getAuthority().equals("ROLE_OPERADOR") || a.getAuthority().equals("ROLE_ADMIN"));
    }

    private void validarProprietarioEStatusAberto(Solicitacao solicitacao, Authentication auth, String acao) {
        if (solicitacao.getStatus() != StatusSolicitacao.ABERTO) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Apenas solicitações com status 'ABERTO' podem ser " + acao + "s.");
        }
        if (auth != null && auth.isAuthenticated()) {
            if (!auth.getCredentials().equals(solicitacao.getSolicitanteId())) {
                throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Apenas o criador da solicitação tem permissão para " + acao + ".");
            }
        }
    }

    private SolicitacaoResponseDTO toDTO(Solicitacao s) {
        return new SolicitacaoResponseDTO(
                s.getId(),
                s.getTitulo(),
                s.getDescricao(),
                s.getCategoria(),
                s.getStatus(),
                s.getSolicitanteNome(),
                s.getDataCriacao(),
                s.getDataConclusao(),
                s.getRespostaOperador()
        );
    }
}