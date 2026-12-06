# language: pt
@implementado
Funcionalidade: UC01 - Criar Ordem de Serviço
  Como atendente
  Quero abrir uma OS com os dados do cliente e do veículo
  Para registrar o atendimento na oficina

  Cenário: Criar OS com dados válidos
    Dado que o atendente informou o CPF "123.456.789-09" do cliente
    E informou o veículo de placa "ABC1D23", marca "Fiat", modelo "Uno" e ano 2020
    E registrou o relato "Barulho ao frear"
    Quando o atendente solicitar a criação da OS
    Então a OS deve ser criada com status "Recebida"
    E o evento "Ordem de serviço criada" deve ser registrado
    E o atendente deve receber a confirmação da criação

  Esquema do Cenário: Bloquear criação com dados inválidos
    Dado que o atendente informou o documento "<documento>" do cliente
    E informou o veículo de placa "<placa>"
    Quando o atendente solicitar a criação da OS
    Então a OS não deve ser criada
    E o sistema deve exibir a mensagem "<mensagem>"

    Exemplos:
      | documento      | placa   | mensagem                 |
      |                | ABC1D23 | CPF/CNPJ é obrigatório   |
      | 111.111.111-11 | ABC1D23 | CPF/CNPJ inválido        |
      | 123.456.789-09 |         | Placa é obrigatória      |
      | 123.456.789-09 | 12345   | Placa inválida           |

  Cenário: Criar OS com cliente novo e serviços solicitados
    Dado que o atendente informou o CPF "123.456.789-09" do cliente
    E informou o veículo de placa "ABC1D23", marca "Fiat", modelo "Uno" e ano 2020
    E registrou o relato "Barulho ao frear"
    E informou o cliente "Maria Silva" com e-mail "maria@email.com"
    E solicitou o serviço 1 do catálogo
    Quando o atendente solicitar a criação da OS
    Então a OS deve ser criada com status "Recebida"
    E a OS deve guardar 1 item solicitado
    E o cadastro do cliente deve ser garantido

  Cenário: Bloquear criação com serviço inexistente
    Dado que o atendente informou o CPF "123.456.789-09" do cliente
    E informou o veículo de placa "ABC1D23", marca "Fiat", modelo "Uno" e ano 2020
    E registrou o relato "Barulho ao frear"
    E solicitou o serviço 99 do catálogo
    Quando o atendente solicitar a criação da OS
    Então a OS não deve ser criada
    E o sistema deve exibir a mensagem "Serviço 99 não encontrado ou inativo"
