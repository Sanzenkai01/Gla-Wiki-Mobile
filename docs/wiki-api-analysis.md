# Análise pública da Wiki GLA

Data da conferência: 30/12/2026.

## Resumo

- `https://wiki.gla.com.br/robots.txt` permite acesso público à API e às páginas normais.
- O `robots.txt` bloqueia apenas páginas especiais (`Especial:`/`Special:`) e `/skins/`; a API não é bloqueada.
- `api.php` identifica MediaWiki 1.36.1, português brasileiro e namespaces padrão/locais.
- `api.php?action=parse&page=...&prop=text|links|images|categories&format=json` permite obter HTML público de artigos, links, imagens e categorias.
- `api.php?action=query&list=allcategories&aclimit=...&format=json` permite listar categorias.
- `api.php?action=query&list=search&srsearch=...&format=json` permite buscar artigos.

## Uso no app

- Somente leitura pública.
- Sem login, edição, escrita na wiki ou tentativa de contornar bloqueios.
- Limitar requisições, usar `User-Agent` identificável, cache e backoff.
- Não substituir conteúdo salvo por falha de rede, resposta vazia ou pacote suspeito.
- Os links e recursos exibidos na WebView devem permanecer no mesmo host da wiki.

## Observação

O endpoint `prop=extracts` não está disponível nesta instalação (parâmetro não reconhecido). A aplicação deve usar `action=parse` para artigos e `action=query` para metadados/busca.
