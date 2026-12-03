# language: pt
Funcionalidade: Alocação de bolsas compatíveis por FEFO
  Para reduzir o descarte de hemocomponentes por vencimento
  Como funcionário do hemocentro
  Quero alocar a quantidade solicitada usando primeiro as bolsas que vencem antes

  Cenário: Selecionar duas bolsas entre três elegíveis
    Dado que a requisição "42" do tipo "A+" pede 2 bolsas de "Hemácias"
    E as bolsas candidatas são
      | codigo | tipo | componente | diasAteVencer | status     |
      | B-10   | O+   | Hemácias   | 10            | DISPONIVEL |
      | B-20   | A-   | Hemácias   | 20            | DISPONIVEL |
      | B-30   | A+   | Hemácias   | 30            | DISPONIVEL |
    Quando confirmo a alocação na data "2026-12-01"
    Então a quantidade alocada é 2 e o status é "CONFIRMADA"
    E as bolsas alocadas seguem FEFO na ordem "B-10, B-20"
