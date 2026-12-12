# language: pt
@implementado
Funcionalidade: UC15 - Notificar o cliente a cada mudança de status da OS
  Como cliente
  Quero receber um e-mail quando a minha OS mudar de status
  Para acompanhar o atendimento sem precisar consultar

  Cenário: Abertura da OS avisa o status Recebida
    Quando o atendente abrir uma OS para a placa "ABC1D23"
    Então o cliente deve ser avisado do status "RECEBIDA"

  Cenário: Início do diagnóstico avisa o novo status
    Dado que existe uma OS número 1 com status "RECEBIDA"
    Quando o mecânico iniciar o diagnóstico da OS 1
    Então o cliente deve ser avisado do status "EM_DIAGNOSTICO"

  Cenário: Operação que não muda o status não gera aviso
    Dado que existe uma OS número 1 com status "EM_DIAGNOSTICO"
    Quando o mecânico registrar a inspeção da OS 1
    Então nenhum aviso de status deve ser enviado
