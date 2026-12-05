package com.rotavital.tuguy.controller;

import com.rotavital.tuguy.contextos.alocacao.application.AlocacaoService;
import com.rotavital.tuguy.model.bolsahemocomponente;
import com.rotavital.tuguy.model.hospital;
import com.rotavital.tuguy.model.requisicao;
import com.rotavital.tuguy.service.bolsahemocomponenteservice;
import com.rotavital.tuguy.service.EspalhamentoHash;
import com.rotavital.tuguy.service.hospitalservice;
import com.rotavital.tuguy.service.requisicaoservice;
import jakarta.validation.Valid;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.List;

@Controller
public class requisicaocontroller {

    private final requisicaoservice Service;
    private final bolsahemocomponenteservice BolsaService;
    private final hospitalservice HospitalService;
    private final AlocacaoService AlocacaoService;

    public requisicaocontroller(requisicaoservice service, bolsahemocomponenteservice bolsaService,
                                hospitalservice hospitalService, AlocacaoService alocacaoService) {
        this.Service = service;
        this.BolsaService = bolsaService;
        this.HospitalService = hospitalService;
        this.AlocacaoService = alocacaoService;
    }

    @ModelAttribute("hospitais")
    public List<hospital> hospitais() {
        return HospitalService.listarTodos();
    }

    @GetMapping("/requisicoes")
    public String nova(requisicao requisicao) {
        return "requisicao";
    }

    @GetMapping("/requisicoes/{id}/editar")
    public String editarRequisicao(@PathVariable Long id, Model model) {
        requisicao requisicao = Service.buscarPorId(id);
        requisicao.setComponente(EspalhamentoHash.normalizarComponente(requisicao.getComponente()));
        model.addAttribute("requisicao", requisicao);
        return "requisicao";
    }

    @GetMapping("/requisicoes/{requisicaoId}/alocar-bolsa")
    public String listarBolsasParaAlocacao(@PathVariable Long requisicaoId, Model model) {
        requisicao requisicao = Service.buscarPorId(requisicaoId);
        List<bolsahemocomponente> bolsas = BolsaService.listarParaAlocacao(
                requisicaoId, requisicao.getTipoSanguineo(), requisicao.getComponente());
        model.addAttribute("requisicao", requisicao);
        model.addAttribute("bolsas", bolsas);
        model.addAttribute("podeAlocar", bolsas.size() >= requisicao.getQuantidadeSolicitada());
        model.addAttribute("podePlanejarRota", BolsaService.temBolsaAlocada(requisicaoId));
        if (requisicao.getHospitalDestino() != null) {
            model.addAttribute("hospitalDestino", HospitalService.buscarPorCodigo(requisicao.getHospitalDestino()));
        }
        return "bolsas";
    }

    @PostMapping("/requisicoes/{requisicaoId}/alocar-bolsa")
    public String confirmarAlocacao(@PathVariable Long requisicaoId,
                                    RedirectAttributes redirectAttributes) {
        requisicao requisicao = Service.buscarPorId(requisicaoId);
        try {
            var alocacao = AlocacaoService.confirmar(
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

    @PostMapping("/requisicoes/{requisicaoId}/alocar-bolsa/{bolsaId}")
    public String alocarBolsa(@PathVariable Long requisicaoId, @PathVariable Long bolsaId,
                              RedirectAttributes redirectAttributes) {
        requisicao requisicao = Service.buscarPorId(requisicaoId);
        try {
            BolsaService.alocar(bolsaId, requisicao);
            redirectAttributes.addFlashAttribute("sucessoAlocacao",
                    "Bolsa alocada para a requisição com sucesso.");
        } catch (IllegalArgumentException | IllegalStateException e) {
            redirectAttributes.addFlashAttribute("erroAlocacao", e.getMessage());
        }

        return "redirect:/requisicoes/" + requisicaoId + "/alocar-bolsa";
    }

    @GetMapping("/bolsas")
    public String listarBolsas(Model model) {
        model.addAttribute("bolsas", BolsaService.listarTodos());
        return "bolsas";
    }

    @GetMapping("/bolsas/nova")
    public String novaBolsa(Model model) {
        bolsahemocomponente bolsa = new bolsahemocomponente();
        model.addAttribute("bolsa", bolsa);
        return "bolsa-form";
    }

    @PostMapping("/bolsas")
    public String salvarBolsa(@Valid bolsahemocomponente bolsa, BindingResult result, Model model,
                              @org.springframework.web.bind.annotation.RequestParam(required = false)
                              Long hospitalEstoqueId,
                              RedirectAttributes redirectAttributes) {
        return salvarBolsaValidada(bolsa, result, model, hospitalEstoqueId, redirectAttributes);
    }

    @PostMapping("/bolsas/{id}")
    public String atualizarBolsa(@PathVariable Long id, @Valid bolsahemocomponente bolsa,
                                 BindingResult result, Model model,
                                 @org.springframework.web.bind.annotation.RequestParam(required = false)
                                 Long hospitalEstoqueId,
                                 RedirectAttributes redirectAttributes) {
        bolsa.setId(id);
        return salvarBolsaValidada(bolsa, result, model, hospitalEstoqueId, redirectAttributes);
    }

    private String salvarBolsaValidada(bolsahemocomponente bolsa, BindingResult result, Model model,
                                       Long hospitalEstoqueId, RedirectAttributes redirectAttributes) {
        model.addAttribute("bolsa", bolsa);

        if (hospitalEstoqueId == null) {
            model.addAttribute("erroHospitalEstoque", "Selecione o hospital onde a bolsa está em estoque.");
            return "bolsa-form";
        }
        if (result.hasErrors()) {
            return "bolsa-form";
        }

        try {
            hospital hospitalOrigem = HospitalService.buscarPorId(hospitalEstoqueId);
            bolsa.setHospitalEstoque(hospitalOrigem);
            if (bolsa.getId() == null) {
                bolsa.setCodigo(null);
                BolsaService.criar(bolsa);
            } else {
                bolsahemocomponente existente = BolsaService.buscarPorId(bolsa.getId())
                        .orElseThrow(() -> new RuntimeException("Bolsa não encontrada com o id: " + bolsa.getId()));
                bolsa.setRequisicao(existente.getRequisicao());
                BolsaService.atualizar(bolsa.getId(), bolsa);
            }
            return "redirect:/menu";
        } catch (IllegalArgumentException e) {
            redirectAttributes.addFlashAttribute("erroBolsa", e.getMessage());
            return "redirect:/menu";
        }
    }

    @GetMapping("/bolsas/{id}/editar")
    public String editarBolsa(@PathVariable Long id, Model model) {
        model.addAttribute("bolsa", BolsaService.buscarPorId(id)
                .orElseThrow(() -> new RuntimeException("Bolsa não encontrada com o id: " + id)));
        return "bolsa-form";
    }

    @PostMapping("/bolsas/{id}/remover")
    public String removerBolsa(@PathVariable Long id) {
        BolsaService.deletar(id);
        return "redirect:/menu";
    }

    @PostMapping("/requisicoes")
    public String salvar(@Valid requisicao requisicao, BindingResult result) {
        if (requisicao.getComponente() == null || requisicao.getComponente().isBlank()) {
            result.rejectValue("componente", "componente.obrigatorio", "Componente é obrigatório");
        }
        if (!HospitalService.existePorCodigo(requisicao.getHospitalDestino())) {
            result.rejectValue("hospitalDestino", "hospitalDestino.invalido",
                    "Selecione um hospital cadastrado.");
        }
        if (result.hasErrors()) {
            return "requisicao";
        }

        Service.salvar(requisicao);
        return "redirect:/menu";
    }

    @PostMapping("/requisicoes/{id}")
    public String atualizarRequisicao(@PathVariable Long id, @Valid requisicao requisicao,
                                      BindingResult result) {
        requisicao.setId(id);
        if (requisicao.getComponente() == null || requisicao.getComponente().isBlank()) {
            result.rejectValue("componente", "componente.obrigatorio", "Componente é obrigatório");
        }
        if (!HospitalService.existePorCodigo(requisicao.getHospitalDestino())) {
            result.rejectValue("hospitalDestino", "hospitalDestino.invalido",
                    "Selecione um hospital cadastrado.");
        }
        if (result.hasErrors()) {
            return "requisicao";
        }

        Service.salvar(requisicao);
        return "redirect:/menu";
    }

    @PostMapping("/requisicoes/{id}/remover")
    public String removerRequisicao(@PathVariable Long id, RedirectAttributes redirectAttributes) {
        if (BolsaService.existePorRequisicao(id)) {
            redirectAttributes.addFlashAttribute(
                    "erroRequisicao",
                    "Não é possível remover esta requisição porque existem bolsas associadas.");
            return "redirect:/menu";
        }

        Service.deletar(id);
        return "redirect:/menu";
    }
}
