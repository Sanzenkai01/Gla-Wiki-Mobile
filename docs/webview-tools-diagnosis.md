# Diagnóstico das ferramentas Personagens e Missões

O console revelou a causa principal: o `WebView` iniciava com `javaScriptEnabled = false`.

Personagens e Missões dependem de scripts inline presentes no HTML público de
`api.php?action=parse`. Esses scripts criam filtros, grades, busca, abas,
progresso e persistência com `localStorage`. Sem JavaScript:

- os marcadores de dados permanecem sem renderização;
- os widgets não executam `DOMContentLoaded`;
- a interface fica vazia ou em "Carregando...";
- o progresso e a escolha de grade/lista não podem ser iniciados.

O app agora:

- habilita JavaScript apenas no documento da Wiki carregado no `WebView`;
- habilita DOM storage para o progresso das missões;
- não registra interfaces JavaScript do Android;
- bloqueia navegação para hosts diferentes de `wiki.gla.com.br`;
- registra mensagens do console para diagnóstico;
- aplica o idioma selecionado ao `<html>` e ao `glaLang`;
- oculta o outro idioma antes da execução dos widgets;
- mantém os scripts inline e os dados JSON no HTML sincronizado;
- usa os fontes de ícones da Wiki para os atalhos.

## Busca

Ao habilitar JavaScript, a caixa de busca interna da página inicial submetia o
formulário do MediaWiki sem o contexto esperado pelo carregador da página,
exibindo o erro técnico `No value for parse`. A busca do aplicativo agora usa
`action=query&list=search` e abre um resultado somente após o toque. Quando o
dispositivo está offline, o índice local do pacote sincronizado é pesquisado.

## Idioma

A causa do inglês incompleto era que o app trocava apenas o estado local e a
preferência `glaLang`, sem carregar o runtime de idioma da Wiki. Os widgets
consultam `window.glaLang.getWidgetLang()` e o menu lateral vem de
`MediaWiki:Sidebar` em português. O app agora fornece o objeto `glaLang`,
reaplica os panes, localiza os grupos/itens do menu e separa o cache por idioma.
