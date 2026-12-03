package com.rotavital.tuguy.contextos.alocacao.presentation;

import com.rotavital.tuguy.contextos.alocacao.application.AlocacaoService;
import com.rotavital.tuguy.model.bolsahemocomponente;
import com.rotavital.tuguy.model.requisicao;
import com.rotavital.tuguy.service.bolsahemocomponenteservice;
import com.rotavital.tuguy.service.hospitalservice;
import com.rotavital.tuguy.service.requisicaoservice;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.List;

@Controller
public class AlocacaoController {

    private final requisicaoservice requisicoes;
    private final bolsahemocomponenteservice estoque;
    private final hospitalservice hospitais;
    private final AlocacaoService alocacoes;

    public AlocacaoController(requisicaoservice requisicoes,
                              bolsahemocomponenteservice estoque,
                              hospitalservice hospitais,
                              AlocacaoService alocacoes) {
        this.requisicoes = requisicoes;
        this.estoque = estoque;
        this.hospitais = hospitais;
        this.alocacoes = alocacoes;
    }

    @GetMapping("/requisicoes/{requisicaoId}/alocar-bolsa")
    public String listarCandidatas(@PathVariable Long requisicaoId, Model model) {
        requisicao requisicao = requisicoes.buscarPorId(requisicaoId);
        List<bolsahemocomponente> bolsas = estoque.listarParaAlocacao(
                requisicaoId, requisicao.getTipoSanguineo(), requisicao.getComponente());
        model.addAttribute("requisicao", requisicao);
        model.addAttribute("bolsas", bolsas);
        model.addAttribute("podeAlocar", bolsas.size() >= requisicao.getQuantidadeSolicitada());
        model.addAttribute("podePlanejarRota", estoque.temBolsaAlocada(requisicaoId));
        if (requisicao.getHospitalDestino() != null) {
            model.addAttribute("hospitalDestino", hospitais.buscarPorCodigo(requisicao.getHospitalDestino()));
        }
        return "bolsas";
    }

    @PostMapping("/requisicoes/{requisicaoId}/alocar-bolsa")
    public String confirmar(@PathVariable Long requisicaoId, RedirectAttributes redirectAttributes) {
        requisicao requisicao = requisicoes.buscarPorId(requisicaoId);
        try {
            var alocacao = alocacoes.confirmar(
                    requisicaoId,
                    requisicao.getTipoSanguineo(),
                    requisicao.getComponente(),
                    requisicao.getQuantidadeSolicitada());
            redirectAttributes.addFlashAttribute(
                    "sucessoAlocacao",
                    alocacao.quantidadeAlocada() + " bolsa(s) alocada(s) por validade (FEFO).");
        } catch (IllegalArgumentException | IllegalStateException e) {
            redirectAttributes.addFlashAttribute("erroAlocacao", e.getMessage());
        }
        return "redirect:/requisicoes/" + requisicaoId + "/alocar-bolsa";
    }
}
