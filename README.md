<div align="center">
  <h1>FUTURE — Plataforma Educacional Digital &amp; Certificação Corporativa</h1>

  <p>
    <strong>Educação profissional com rigor acadêmico, pagamentos híbridos, governança mobile completa e certificação digital auditável via QR Code.</strong>
  </p>

  <p>
    <img src="https://img.shields.io/badge/Android-Min%20SDK%2024%20%7C%20Target%20SDK%2036-3DDC84?style=for-the-badge&logo=android&logoColor=white" alt="Android SDK" />
    <img src="https://img.shields.io/badge/Kotlin%20%2B%20Compose-Material%203-7F52FF?style=for-the-badge&logo=kotlin&logoColor=white" alt="Kotlin & Jetpack Compose" />
    <img src="https://img.shields.io/badge/Firebase-Functions%20%7C%20Firestore%20%7C%20Storage-FFCA28?style=for-the-badge&logo=firebase&logoColor=black" alt="Firebase Suite" />
    <img src="https://img.shields.io/badge/Compliance-LGPD%20%E2%80%A2%20ECA%20%E2%80%A2%20CDC-0EA5E9?style=for-the-badge" alt="LGPD ECA CDC" />
    <img src="https://img.shields.io/badge/Pagamentos-Asaas%20%2B%20Google%20Play%20Billing-10B981?style=for-the-badge" alt="Pagamentos Híbridos" />
  </p>
</div>

---

## Sumário Executivo

O **FUTURE** (*Vision Future of Technology*) é uma plataforma educacional Android nativa desenvolvida para instituições de ensino livre, escolas técnicas, edtechs e empresas que capacitam colaboradores ou comercializam trilhas de conhecimento profissional em escala.

Diferente de aplicativos genéricos que funcionam apenas como reprodutores de vídeo, o **FUTURE** reúne em uma arquitetura unificada: **vitrine comercial, streaming adaptativo com cache offline privado, validação real de presença por carga horária, avaliações com controle antifraude, emissão de certificados em PDF de 2 páginas com QR Code, portal público de autenticidade, conformidade integral com LGPD/ECA/CDC e um Painel Administrativo mobile completo para gestão integral pelo celular**.

---

## Por que o FUTURE se destaca frente a outros aplicativos de cursos?

| Pilar de Valor | Aplicativos Comuns de Cursos | Plataforma FUTURE |
| :--- | :--- | :--- |
| **Autenticidade de Certificados** | Imagem estática simples, sem verso programático ou verificação externa | **PDF A4 de 2 páginas** (frente com CNPJ + QR Code; verso com conteúdo programático por módulos conforme LDB) + **Portal Web público** de conferência antifraude e bloqueio de alteração cadastral pós-emissão |
| **Controle de Presença & Mérito** | Marca aula como concluída com apenas 1 clique | **Telemetria de presença real**: exige cumprimento de 100% das aulas, carga horária mínima em minutos/horas e nota mínima configurável na avaliação (com embaralhamento de questões e intervalo entre tentativas) |
| **Estratégia de Monetização** | Preso a um único gateway ou taxa fixa de loja | **Motor Híbrido Dinâmico** alternável em tempo real no Admin: **Asaas Direto** (PIX, Cartão, Boleto), **Google Play Billing** (compras avulsas e assinaturas VIP nativas) ou **Somente Consumo** (*Reader App* sem comissão de loja) |
| **Proteção Jurídica (BR)** | Termos genéricos sem automação de direitos | **Pronto para LGPD, ECA e CDC**: exportação integral dos dados do aluno em JSON, exclusão de conta no app e via Web, consentimento parental verificável para menores e solicitação/moderação de reembolso de **7 dias (CDC)** |
| **Modo Offline & Privacidade** | Solicita permissões amplas de galeria/armazenamento | **Armazenamento interno privado** (`filesDir`) com zero permissões invasivas — em total conformidade com as políticas da Google Play Store |
| **Gestão Corporativa Mobile** | Exige painel web separado para tarefas diárias | **Painel Admin completo no próprio aplicativo**: criação de cursos/videoaulas pelo celular, banners do feed, planos VIP, correções, cupons, comunicados segmentados, moderação de dúvidas (Q&A), denúncias, logs de auditoria e exportação **CSV** |

---

## Apresentação Visual do Aplicativo (Telas Reais em Produção)

Todas as capturas abaixo foram extraídas diretamente do aplicativo **FUTURE** em execução em dispositivo Android, demonstrando a identidade visual executiva em **Jetpack Compose Material 3**, a fluidez da navegação lateral fixa, o alternador instantâneo de tema (claro/escuro) e a profundidade do ecossistema administrativo.

### Parte I — Experiência do Aluno, Navegação e Comunicação (`1` a `4`)

<table>
  <tr>
    <td width="50%" valign="top" align="center">
      <img src="docs/images/1.jpg" alt="Tela 1 — Início FUTURE" width="240" />
      <br />
      <strong>Imagem 1 — Tela Inicial (Início)</strong>
    </td>
    <td width="50%" valign="top" align="center">
      <img src="docs/images/2.jpg" alt="Tela 2 — Catálogo de Cursos FUTURE" width="240" />
      <br />
      <strong>Imagem 2 — Catálogo Inteligente &amp; Filtros</strong>
    </td>
  </tr>
  <tr>
    <td valign="top">
      <ul>
        <li><strong>Cabeçalho institucional:</strong> identidade visual FUTURE, alternador rápido de <strong>Modo Escuro / Claro</strong>, acesso ao <strong>Carrinho</strong>, <strong>Notificações</strong> e <strong>Menu Corporativo</strong>.</li>
        <li><strong>Hero Banner dinâmico:</strong> saudação personalizada ao aluno com posicionamento de marca (<em>"VISION FUTURE — VOCÊ PRECISA EVOLUIR"</em>).</li>
        <li><strong>Descoberta imediata:</strong> campo de busca direta e atalhos rápidos por áreas de formação (<em>Informática, Administração, Recursos Humanos</em>), além da barra lateral fixa com <em>Início, Catálogo, Estudos, Chamados e Perfil</em>.</li>
      </ul>
    </td>
    <td valign="top">
      <ul>
        <li><strong>Catálogo unificado:</strong> tela dedicada à exploração completa da grade de cursos publicados pela instituição.</li>
        <li><strong>Filtros segmentados:</strong> alternância instantânea entre <em>Todos</em>, <em>Favoritos</em> e trilhas temáticas (como <em>Informática</em> e <em>Administração</em>).</li>
        <li><strong>Busca por curso ou tema:</strong> localização rápida de formações para impulsionar a taxa de matrícula e conversão comercial.</li>
      </ul>
    </td>
  </tr>
  <tr>
    <td width="50%" valign="top" align="center">
      <img src="docs/images/3.jpg" alt="Tela 3 — Menu Corporativo e Acesso Rápido" width="240" />
      <br />
      <strong>Imagem 3 — Menu Corporativo &amp; Governança</strong>
    </td>
    <td width="50%" valign="top" align="center">
      <img src="docs/images/4.jpg" alt="Tela 4 — Central de Notificações e Preferências" width="240" />
      <br />
      <strong>Imagem 4 — Notificações &amp; Preferências</strong>
    </td>
  </tr>
  <tr>
    <td valign="top">
      <ul>
        <li><strong>Menu executivo de acesso rápido:</strong> reúne em um só lugar <em>Assinaturas VIP, Avaliações, Certificados, Chamados, Denunciar</em> e o botão exclusivo <strong>Painel Admin</strong>.</li>
        <li><strong>Segurança baseada em perfil:</strong> exibe o selo <strong>ADMIN</strong> exclusivamente para contas administrativas autorizadas via autenticação Google e regras de servidor.</li>
      </ul>
    </td>
    <td valign="top">
      <ul>
        <li><strong>Preferências granulares (LGPD):</strong> o usuário controla individualmente alertas de <em>Estudo e Mensagens</em> (suporte, matrículas, provas e certificados) e <em>Novidades e Comunicados</em>.</li>
        <li><strong>Central interativa de mensagens:</strong> lista cronológica de notificações recebidas (chamados e comunicados oficiais) com botão de ação direta <strong>Responder</strong>.</li>
      </ul>
    </td>
  </tr>
</table>

---

### Parte II — Painel Administrativo Mobile 360° (`5` a `14`)

O **Painel Admin** do FUTURE permite operar toda a operação acadêmica, comercial, financeira e de compliance diretamente pelo smartphone, sem depender de ferramentas externas:

<table>
  <tr>
    <td width="50%" valign="top" align="center">
      <img src="docs/images/5.jpg" alt="Tela 5 — Painel Admin Dashboard" width="240" />
      <br />
      <strong>Imagem 5 — Dashboard Executivo &amp; Manutenção</strong>
    </td>
    <td width="50%" valign="top" align="center">
      <img src="docs/images/6.jpg" alt="Tela 6 — Painel Admin Cursos e Vídeos" width="240" />
      <br />
      <strong>Imagem 6 — Gestão de Cursos &amp; Upload de Vídeos</strong>
    </td>
  </tr>
  <tr>
    <td valign="top">
      <ul>
        <li><strong>Indicadores em tempo real:</strong> monitora <em>Receita Confirmada</em>, número de <em>Clientes</em>, <em>Cursos / Banners</em>, <em>Planos / Assinaturas</em>, <em>Pedidos Pendentes</em> e <em>Chamados / Denúncias</em>.</li>
        <li><strong>Governança e equipe:</strong> área dedicada de <em>Manutenção</em> controlada e cadastro dinâmico de novos <strong>Administradores</strong> por e-mail.</li>
      </ul>
    </td>
    <td valign="top">
      <ul>
        <li><strong>Publicação mobile completa:</strong> botão <em>+ Criar Curso</em> integrado ao formulário de inclusão de videoaulas diretamente do dispositivo (<em>Selecionar vídeo do celular</em>).</li>
        <li><strong>Estrutura pedagógica detalhada:</strong> organização por número de <em>Módulo</em>, <em>Aula</em>, <em>Nome do módulo</em>, <em>Título</em>, atalhos rápidos de duração (<em>15, 30, 60, 90 min</em>) e descrição.</li>
      </ul>
    </td>
  </tr>
  <tr>
    <td width="50%" valign="top" align="center">
      <img src="docs/images/7.jpg" alt="Tela 7 — Painel Admin Feed Home e Banners" width="240" />
      <br />
      <strong>Imagem 7 — Gestão de Feed Home &amp; Banners</strong>
    </td>
    <td width="50%" valign="top" align="center">
      <img src="docs/images/8.jpg" alt="Tela 8 — Painel Admin Planos de Assinatura" width="240" />
      <br />
      <strong>Imagem 8 — Gestão de Planos VIP</strong>
    </td>
  </tr>
  <tr>
    <td valign="top">
      <ul>
        <li><strong>Vitrine promocional dinâmica:</strong> gerenciamento de banners publicados na tela inicial através do fluxo <em>+ Novo Banner</em>.</li>
        <li><strong>Comunicação visual ágil:</strong> permite destacar campanhas de matrículas, lançamentos corporativos e avisos institucionais em segundos.</li>
      </ul>
    </td>
    <td valign="top">
      <ul>
        <li><strong>Receita recorrente:</strong> criação e administração de planos de assinatura (<em>+ Novo Plano</em>) para acesso contínuo ao portfólio de cursos.</li>
        <li><strong>Flexibilidade comercial:</strong> suporta modelos de assinatura total ou por trilhas específicas, integrados ao checkout selecionado.</li>
      </ul>
    </td>
  </tr>
  <tr>
    <td width="50%" valign="top" align="center">
      <img src="docs/images/9.jpg" alt="Tela 9 — Painel Admin Correções Pedagógicas" width="240" />
      <br />
      <strong>Imagem 9 — Fila de Correções Pedagógicas</strong>
    </td>
    <td width="50%" valign="top" align="center">
      <img src="docs/images/10.jpg" alt="Tela 10 — Painel Admin Financeiro e CSV" width="240" />
      <br />
      <strong>Imagem 10 — Financeiro, Cupons &amp; Exportação CSV</strong>
    </td>
  </tr>
  <tr>
    <td valign="top">
      <ul>
        <li><strong>Controle de qualidade acadêmica:</strong> centraliza todas as entregas e atividades dos alunos que aguardam revisão ou atribuição de nota pelo corpo docente.</li>
        <li><strong>Rastreabilidade:</strong> mantém o acompanhamento organizado até a liberação final para certificação.</li>
      </ul>
    </td>
    <td valign="top">
      <ul>
        <li><strong>Exportação gerencial em 1 clique:</strong> geração de relatórios <strong>CSV</strong> de <em>Pedidos</em>, <em>Alunos</em> e <em>Certificados</em> para contabilidade, RH e auditoria.</li>
        <li><strong>Motor comercial:</strong> criação de <em>Cupons de desconto</em> (<em>+ Novo Cupom</em>) e acompanhamento de pedidos e assinaturas em tempo real.</li>
      </ul>
    </td>
  </tr>
  <tr>
    <td width="50%" valign="top" align="center">
      <img src="docs/images/11.jpg" alt="Tela 11 — Painel Admin Moderação de Denúncias" width="240" />
      <br />
      <strong>Imagem 11 — Canal de Denúncias &amp; Compliance</strong>
    </td>
    <td width="50%" valign="top" align="center">
      <img src="docs/images/12.jpg" alt="Tela 12 — Painel Admin Disparo de Comunicados" width="240" />
      <br />
      <strong>Imagem 12 — Disparo de Comunicados Segmentados</strong>
    </td>
  </tr>
  <tr>
    <td valign="top">
      <ul>
        <li><strong>Ouvidoria e conformidade:</strong> fila dedicada para recebimento, análise e tratamento de denúncias registradas pelos usuários no aplicativo.</li>
        <li><strong>Alinhamento às políticas da loja:</strong> garante governança ativa sobre conteúdos, conduta e segurança da comunidade educacional.</li>
      </ul>
    </td>
    <td valign="top">
      <ul>
        <li><strong>Mensageria institucional:</strong> criação de comunicados com <em>Título</em>, <em>Mensagem</em> e classificação por categoria (<em>Comunicado, Aula, Avaliação, Assinaturas</em>).</li>
        <li><strong>Direcionamento inteligente (Deep Link):</strong> escolha da tela de destino exata (<em>Central, Início, Catálogo, Planos VIP, Estudos, Chamados</em>) ao clicar na notificação.</li>
      </ul>
    </td>
  </tr>
  <tr>
    <td width="50%" valign="top" align="center">
      <img src="docs/images/13.jpg" alt="Tela 13 — Painel Admin Logs e Auditoria" width="240" />
      <br />
      <strong>Imagem 13 — Logs de Erros &amp; Auditoria Admin</strong>
    </td>
    <td width="50%" valign="top" align="center">
      <img src="docs/images/14.jpg" alt="Tela 14 — Painel Admin Dúvidas dos Alunos" width="240" />
      <br />
      <strong>Imagem 14 — Central de Dúvidas dos Alunos (Q&amp;A)</strong>
    </td>
  </tr>
  <tr>
    <td valign="top">
      <ul>
        <li><strong>Observabilidade integrada:</strong> separação clara entre <em>Erros</em> técnicos capturados em campo e <em>Auditoria Admin</em> com histórico das ações operacionais.</li>
        <li><strong>Confiabilidade corporativa:</strong> facilita suporte técnico ágil e rastreabilidade completa das alterações administrativas.</li>
      </ul>
    </td>
    <td valign="top">
      <ul>
        <li><strong>Tutoria centralizada:</strong> agrega as perguntas enviadas pelos alunos diretamente nas aulas para resposta rápida dos instrutores e administradores.</li>
        <li><strong>Aumento de retenção:</strong> elimina gargalos de aprendizado mantendo o canal pedagógico acessível dentro da mesma plataforma.</li>
      </ul>
    </td>
  </tr>
</table>

---

## Requisitos Levantados para a Criação do Projeto FUTURE

O desenvolvimento do **FUTURE** foi estruturado sobre cinco pilares de engenharia, negócio e conformidade legal:

### 1. Requisitos Funcionais (Jornada do Aluno & Monetização)
- **Autenticação Segura:** Login com Google via Jetpack **Credential Manager**, cadastro e login por e-mail/senha, recuperação de senha e persistência segura de sessão.
- **Catálogo & Assinaturas:** Suporte simultâneo a venda avulsa de cursos, carrinho multi-item, preços promocionais, cupons (% ou R$ fixo com validade e limite de usos) e planos recorrentes de assinatura VIP com acesso total ou seletivo.
- **Checkout Server-Side:** Geração de cobranças **PIX**, **Cartão de Crédito** e **Boleto** via Cloud Functions (Asaas API v3), além de fluxo nativo via **Google Play Billing (`BillingClient 7.1`)** validado no servidor.
- **Ambiente de Aprendizagem:** Aulas em Vídeo, Texto, Apostila PDF (visualizador nativo com zoom e gestos), Imagem/Slide em tela cheia e Exercícios práticos; marcação de progresso, fila de download offline e fórum de dúvidas por aula.
- **Avaliação & Certificação:** Provas configuráveis por curso com nota mínima, banco de questões embaralhado, justificativa por questão e intervalo de espera (*cooldown*) entre reprovações; geração local de PDF 2 páginas com QR Code e portal web público de conferência.
- **Pós-Venda & Suporte:** Histórico detalhado de pedidos, solicitação automática de reembolso dentro da janela legal de **7 dias (CDC)**, chamados de suporte em tempo real com envio de imagens moderado e central de notificações push (FCM) com preferências configuráveis.

### 2. Requisitos Funcionais (Painel Administrativo & Operação)
- **Acesso Administrativo Restrito:** Elevação de privilégio garantida exclusivamente ao e-mail administrador raiz (e administradores autorizados) autenticado via provedor `google.com`, validada no cliente, nas regras do Firestore e nas Cloud Functions.
- **Gestão Completa de Conteúdo:** CRUD de cursos, módulos, aulas, banners do feed, avaliações e planos VIP, com **duplicação instantânea de cursos**, prévia ao vivo de aulas e upload direto de vídeo/mídia do dispositivo para o **Firebase Storage**.
- **Operação Financeira & Pedagógica:** Moderação de solicitações de reembolso (aprovar/recusar com estorno automático Asaas), criação e controle de cupons, correção de exercícios, resposta/moderação de dúvidas dos alunos, atendimento de chamados, análise de denúncias, disparo de comunicados e exportação de relatórios **CSV**.
- **Configuração Dinâmica & Observabilidade:** Aba `Config` para alterar razão social/CNPJ da instituição, URL pública do portal, e-mail de suporte/DPO e modo de cobrança (`ASAAS_DIRECT`, `PLAY_BILLING`, `CONSUMPTION_ONLY`) em tempo real; abas dedicadas de **Erros** e **Auditoria Admin**.

### 3. Requisitos Jurídicos & Compliance (Brasil + Google Play)
- **LGPD (Lei nº 13.709/2018):** Termo de consentimento no primeiro acesso, portal público de Política de Privacidade (`/privacidade.html`), portabilidade/exportação de dados do titular em JSON e exclusão definitiva de conta tanto dentro do app quanto por formulário público web (`/excluir-conta.html`).
- **ECA (Estatuto da Criança e do Adolescente):** Verificação etária no perfil e fluxo de consentimento parental com token verificável em `/aprovacao-responsavel.html`.
- **CDC (Código de Defesa do Consumidor):** Fluxo transparente de direito de arrependimento em até 7 dias corridos após compra confirmada.
- **LDB (Lei nº 9.394/1996) & Decreto nº 5.154/2004:** Estrutura de certificado para cursos livres com carga horária explícita, aproveitamento final, CNPJ da instituição emissora e conteúdo programático no verso.
- **Google Play Developer Policy:** Zero permissões amplas de armazenamento (`READ_EXTERNAL_STORAGE` / `READ_MEDIA_*`), uso exclusivo do Photo Picker nativo e conformidade com regras de pagamento digital (`BillingMode`).

### 4. Requisitos Não Funcionais, Segurança & Arquitetura
- **Arquitetura Clean / MVVM:** Separação clara entre `domain` (modelos e serviços como geração de PDF), `data` (repositórios Firebase e clientes Retrofit/OkHttp) e `ui` (telas Jetpack Compose e `ViewModel` com `StateFlow`).
- **Segurança OWASP MASVS:**
  - Nenhuma chave de produção (`ASAAS_API_KEY`, `ASAAS_WEBHOOK_TOKEN`, `GOOGLE_PLAY_SERVICE_ACCOUNT_JSON`) é armazenada no APK — todo processamento sensível ocorre nas **Cloud Functions** (`southamerica-east1`).
  - Comunicação estrita via **HTTPS / TLS moderno** com *redirects* bloqueados e redação automática de tokens e PII em logs (`AppErrorLogger`).
  - **Zero-Trust no Firestore & Storage:** Regras granulares (`firestore.rules` e `storage.rules`) validadas por suíte automatizada de testes no Firebase Emulator (`18/18` testes aprovados).
  - **Firebase App Check:** Proteção com *Play Integrity* em produção e *Debug Provider* em desenvolvimento.
  - **Moderação de Mídia:** Verificação de *magic bytes* em uploads e moderação automática opcional no backend para imagens enviadas no suporte.

### 5. Requisitos Técnicos & Stack Completa

| Camada | Tecnologias e Versões Utilizadas |
| :--- | :--- |
| **App Android** | Kotlin `2.4.21`, Jetpack Compose (BOM `2024.09.00`), Material Design 3, AGP `9.1.1`, Min SDK `24` (Android 7.0) -> Target/Compile SDK `36` |
| **Mídia & UI** | AndroidX Media3 ExoPlayer `1.6.1`, Coil & Coil-GIF `2.7.0`, ZXing Core `3.5.3`, Android `PdfDocument`, Biometric `1.1.0` |
| **Rede & Dados** | Retrofit `2.12.0`, OkHttp `4.12.0`, Moshi Kotlin `1.15.2` (KSP), DataStore Preferences `1.1.7` |
| **Firebase Suite (BOM `35.1.0`)** | Auth + Credential Manager (`1.5.0`), Firestore `(default)`, Cloud Storage, Cloud Messaging (FCM), Analytics, Crashlytics (`3.0.8`), App Check (Play Integrity) |
| **Backend Serverless** | Firebase Cloud Functions v2 (Node.js `>=20`, TypeScript `5.7.3`, região `southamerica-east1`), Asaas API v3, Google Play Developer API |
| **Portal Web Público** | Firebase Hosting (`https://future-3ccdc.web.app`) com páginas responsivas de validação de certificado, privacidade, exclusão de conta e consentimento |
| **Qualidade & Testes** | JUnit 4, Robolectric `4.16.1`, Kotlinx Coroutines Test e suíte de testes de regras Firestore (`node --test` com Firebase Emulator) |

---

## Estrutura do Projeto

```text
.
├── app/                         # Aplicativo Android (Kotlin + Jetpack Compose M3)
│   └── src/main/java/com/example/
│       ├── core/                # AppCheck, Logger/Crashlytics, MediaUtils, Storage/Offline
│       ├── data/                # Repositórios Firestore, PlayBillingManager e PaymentGatewayService
│       ├── domain/              # Modelos de domínio, regras CDC e CertificatePdfGenerator
│       └── ui/                  # Telas de Aluno, Player, Certificados, Perfil e Painel Admin
├── functions/                   # Cloud Functions v2 em TypeScript (Asaas, Play Billing, CDC, Q&A, Push)
├── hosting/                     # Portal Web público (Certificados QR, Privacidade, Exclusão, ECA)
├── docs/images/                 # Capturas oficiais numeradas do aplicativo (1.jpg a 14.jpg)
├── firestore.rules              # Regras de segurança zero-trust do banco Firestore
├── firestore.indexes.json       # Índices compostos otimizados de consulta
├── storage.rules                # Regras de acesso e validação de arquivos no Cloud Storage
└── GUIA_PRODUCAO_FUTURE.pdf     # Dossiê executivo formal e manual de implantação
```

---

## Como Executar e Implantar

> Um dossiê executivo formal e guia passo a passo completo para publicação em produção também está disponível em [`GUIA_PRODUCAO_FUTURE.pdf`](GUIA_PRODUCAO_FUTURE.pdf).

### 1. Pré-requisitos
- **Android Studio** (compatível com AGP `9.1.1` / JDK 17+)
- **Node.js 20+** e **Firebase CLI** (`npm i -g firebase-tools`)
- Projeto Firebase configurado no plano **Blaze** (necessário para Cloud Functions e integrações externas) com **Authentication**, **Firestore**, **Cloud Storage** e **Hosting** ativos

### 2. Implantar Backend, Regras e Portal Web
```bash
firebase login
firebase use future-3ccdc

# Cadastre os segredos de pagamento com segurança no servidor
firebase functions:secrets:set ASAAS_API_KEY
firebase functions:secrets:set ASAAS_WEBHOOK_TOKEN

# Compile e publique Functions, Regras, Índices, Hosting e Storage
npm --prefix functions run build
firebase deploy --only firestore,functions,hosting,storage
```

### 3. Configurar Variáveis do Aplicativo Android
Configure os segredos no ambiente de build (ou arquivo `.env` local baseado em `.env.example`, nunca versionado):

```properties
PAYMENT_BACKEND_URL=https://southamerica-east1-future-3ccdc.cloudfunctions.net
# Opcional apenas para testes locais em build Debug (nunca use chave de produção no APK):
PAYMENT_API_KEY=MY_SANDBOX_KEY
```

### 4. Compilar e Rodar Testes
```bash
# Testes unitários e Robolectric do aplicativo Android
gradle :app:testDebugUnitTest

# Verificação de build das Cloud Functions
npm --prefix functions run lint && npm --prefix functions run build

# Testes automatizados das regras de segurança no Firestore Emulator
firebase emulators:exec --only firestore "FIRESTORE_EMULATOR_HOST=127.0.0.1:8085 node --test firestore.test.js"
```

---

<div align="center">
  <p>
    <strong>FUTURE Educação e Tecnologia</strong> • Arquitetado para escala, segurança e credibilidade corporativa.
  </p>
</div>
