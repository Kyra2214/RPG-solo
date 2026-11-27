#!/usr/bin/env python3
"""PF-02: gera rules/src/main/resources/packages/sistema-proprio/perfil-editorial.json.

Parte editorial (tags, cenário, gancho, botão) escrita aqui, por subgrupo e categoria da taxonomia, com exceções por id.
Parte derivada: vantagens por grupo, lidas das seções `# --- Nome ---` de tracos.txt cujo nome (sem acento) é um id
de classe ou profissão. Seções que não são entrada do catálogo vão para `gruposSemEntrada` (nunca adivinhadas).
Status "proposto": conteúdo editorial aguardando revisão do autor (D-15). Uso: python3 tools/gerar_perfil_editorial.py
"""
import json, re, unicodedata, pathlib

RAIZ = pathlib.Path(__file__).resolve().parent.parent
PKG = RAIZ / "rules/src/main/resources/packages/sistema-proprio"


def slug(t):
    t = unicodedata.normalize("NFD", t.lower())
    t = "".join(c for c in t if not unicodedata.combining(c))
    return re.sub(r"[^a-z0-9]+", "-", t).strip("-")


def g(tags, cenario, gancho, botao):
    return {"tags": tags, "cenario": cenario, "gancho": gancho, "botao": botao}


SEM = {"semGancho": True}


def sem(tags):
    return {"tags": tags, "semGancho": True}


PROF_SUB = {
    "Metal, minas e armas": g(["metal", "forja", "oficio-pesado"], "ferraria", "Na lida com o metal, o seu ofício de {oficio} é conhecido por quem passa.", "Examinar o trabalho em metal"),
    "Madeira, pedra e barro": g(["construcao-manual", "oficina"], "oficina", "Na oficina, o seu ofício de {oficio} faz diferença.", "Avaliar a obra com o olhar de {oficio}"),
    "Tecido e couro": g(["tecido", "couro", "oficina"], "oficina", "Entre panos e couros, o seu ofício de {oficio} é reconhecido.", "Examinar o tecido e o couro"),
    "Joias e gemas": g(["gemas", "luxo"], "joalheria", "Quem negocia pedras e joias respeita o seu ofício de {oficio}.", "Avaliar a peça de perto"),
    "Artes e espetáculo": g(["palco", "plateia"], "taverna", "Onde há plateia, o seu ofício de {oficio} chama a atenção.", "Chamar a atenção do público"),
    "Preparados e fragrâncias": g(["preparados", "essencias"], "oficina", "O cheiro e o preparo denunciam o seu ofício de {oficio}.", "Cheirar e analisar a mistura"),
    "Cozinha e bebida": g(["cozinha", "bebida"], "taverna", "Na cozinha, o seu ofício de {oficio} fala por si.", "Provar e avaliar o preparo"),
    "Lavoura e criação": g(["campo", "criacao"], "fazenda", "No campo, o seu ofício de {oficio} é conhecido.", "Examinar a terra e os animais"),
    "Guias e caça": g(["trilha", "caca", "ermo"], "trilha", "Quem conhece o ermo reconhece o seu ofício de {oficio}.", "Procurar rastros e trilhas"),
    "Animais": g(["animais", "montaria"], "estabulo", "Os animais reagem ao seu ofício de {oficio}.", "Observar o comportamento dos animais"),
    "Ciências da natureza": g(["natureza", "estudo-de-campo"], "campo-aberto", "Para quem estuda a natureza, o seu ofício de {oficio} vale muito.", "Examinar a natureza ao redor"),
    "Mar e pesca": g(["mar", "porto"], "porto", "No porto, o seu ofício de {oficio} é bem-vindo.", "Observar a água e os barcos"),
    "Estrada e correio": g(["estrada", "mensagens"], "estalagem", "Quem vive na estrada conhece o seu ofício de {oficio}.", "Perguntar por notícias da estrada"),
    "Letras e ensino": g(["letras", "arquivos"], "biblioteca", "Entre livros e escritas, o seu ofício de {oficio} é respeitado.", "Examinar os escritos"),
    "Passado e relíquias": g(["reliquias", "antiguidades"], "ruinas", "Quem lida com o passado sabe o valor do seu ofício de {oficio}.", "Examinar a relíquia"),
    "Construção": g(["construcao", "obra"], "obra", "Numa obra, o seu ofício de {oficio} é procurado.", "Avaliar a estrutura"),
    "Engenho e mecânica": g(["mecanismos", "engenho"], "oficina", "Diante de um mecanismo, o seu ofício de {oficio} se destaca.", "Examinar o mecanismo"),
    "Cuidados": g(["cuidados", "feridos"], "casa-de-cura", "Onde há feridos, o seu ofício de {oficio} é chamado.", "Cuidar de quem precisa"),
    "Comércio e contas": g(["comercio", "contas"], "mercado", "No mercado, o seu ofício de {oficio} é bem visto.", "Avaliar preços e mercadorias"),
    "Hospedagem e cuidados pessoais": g(["hospedagem", "conversa"], "estalagem", "Na hospedaria, o seu ofício de {oficio} rende conversas.", "Conversar com os frequentadores"),
    "Lei e diplomacia": g(["lei", "corte"], "tribunal", "Onde a lei pesa, o seu ofício de {oficio} é ouvido.", "Examinar os documentos e as regras"),
    "Investigação e segredos": g(["investigacao", "segredos"], "cidade", "Quem guarda segredos teme o seu ofício de {oficio}.", "Procurar pistas"),
    "Proteção e captura": g(["protecao", "captura"], "cidade", "Quem precisa de proteção procura o seu ofício de {oficio}.", "Vigiar os arredores"),
}
PROF_CAT = {
    "Produção e ofícios": g(["producao"], "oficina", "O seu ofício de {oficio} é conhecido na vizinhança.", "Usar o seu ofício de {oficio}"),
    "Criação e arte": g(["criacao"], "oficina", "O seu ofício de {oficio} atrai curiosos.", "Usar o seu ofício de {oficio}"),
    "Comida e campo": g(["campo"], "mercado", "O seu ofício de {oficio} alimenta a vizinhança.", "Usar o seu ofício de {oficio}"),
    "Natureza e animais": g(["natureza"], "campo-aberto", "O seu ofício de {oficio} serve em campo aberto.", "Usar o seu ofício de {oficio}"),
    "Mar e estrada": g(["viagem"], "estalagem", "O seu ofício de {oficio} anda pelo mundo.", "Usar o seu ofício de {oficio}"),
    "Saber e estudo": g(["estudo"], "biblioteca", "O seu ofício de {oficio} vem do estudo.", "Usar o seu ofício de {oficio}"),
    "Engenharia e construção": g(["engenharia"], "obra", "O seu ofício de {oficio} constrói coisas que duram.", "Usar o seu ofício de {oficio}"),
    "Cura e saúde": g(["saude"], "casa-de-cura", "O seu ofício de {oficio} salva vidas.", "Usar o seu ofício de {oficio}"),
    "Comércio e serviços": g(["servicos"], "mercado", "O seu ofício de {oficio} atende a todos.", "Usar o seu ofício de {oficio}"),
    "Lei, investigação e proteção": g(["ordem"], "cidade", "O seu ofício de {oficio} mantém a ordem.", "Usar o seu ofício de {oficio}"),
}
PROF_ID = {
    "ferreiro": g(["metal", "forja", "ferraria"], "ferraria", "Na ferraria, alguém procura um aventureiro que também entenda de {oficio}.", "Pegar o martelo e examinar a forja"),
}

CLS_SUB = {
    "Linha de frente": g(["combate-direto", "defesa"], "campo-de-treino", "O treino de {papel} é reconhecido por quem luta ao seu lado.", "Avaliar quem está por perto"),
    "Defensores e juramentados": g(["juramento", "protecao"], "templo", "O juramento de {papel} pesa sobre você.", "Procurar quem precisa de proteção"),
    "Lâmina e artes marciais": g(["duelo", "disciplina"], "campo-de-treino", "Sua disciplina de {papel} não passa despercebida.", "Medir a postura de quem está por perto"),
    "Furtivos": g(["furtividade", "sombras"], "beco", "Os instintos de {papel} sentem o que se esconde por perto.", "Procurar saídas e esconderijos"),
    "Arco e tiro": g(["distancia", "pontaria"], "muralha", "O olhar de {papel} escolhe o melhor ponto de tiro.", "Escolher uma posição elevada"),
    "Arcanistas": g(["magia", "estudo-arcano"], "torre", "Os sinais do arcano chamam a atenção de {papel}.", "Procurar vestígios de magia"),
    "Mente e ilusão": g(["mente", "ilusao"], "feira", "A mente de {papel} percebe o que os outros escondem.", "Ler as intenções de quem está por perto"),
    "Cura": g(["cura", "feridos"], "casa-de-cura", "O dever de {papel} aponta para quem sofre.", "Procurar quem precisa de cuidados"),
    "Fé e visão": g(["fe", "visao"], "templo", "A fé de {papel} sente o que ronda o lugar.", "Buscar sinais do sagrado"),
    "Exploração": g(["exploracao", "ermo"], "trilha", "O faro de {papel} lê o terreno à frente.", "Estudar o terreno"),
    "Feras e criaturas": g(["feras", "natureza"], "campo-aberto", "As criaturas por perto reagem a {papel}.", "Procurar sinais de criaturas"),
    "Mar": g(["mar", "navegacao"], "porto", "O cheiro da maré chama {papel} de volta ao mar.", "Observar os navios e a maré"),
    "Liderança e diplomacia": g(["lideranca", "negociacao"], "praca", "Quem busca direção olha para {papel}.", "Avaliar as lideranças do lugar"),
    "Estudo e investigação": g(["estudo", "investigacao"], "biblioteca", "A curiosidade de {papel} fareja um mistério.", "Examinar os detalhes do lugar"),
    "Engenho e arte": g(["engenho", "arte"], "oficina", "O engenho de {papel} reconhece boas ideias.", "Examinar o que há de curioso"),
}
CLS_CAT = {
    "Combate corpo a corpo": g(["combate"], "campo-de-treino", "O treino de {papel} pesa na vizinhança.", "Avaliar quem está por perto"),
    "Furtivos e distância": g(["sutileza"], "beco", "Os instintos de {papel} estão alertas.", "Observar os arredores"),
    "Magia e mistérios": g(["misterio"], "torre", "O mistério chama {papel}.", "Procurar sinais estranhos"),
    "Fé, cura e espírito": g(["espirito"], "templo", "O espírito de {papel} se inquieta.", "Buscar sinais do sagrado"),
    "Natureza, viagem e mar": g(["viagem"], "trilha", "A estrada chama {papel}.", "Observar o caminho"),
    "Intelecto, liderança e ofício": g(["intelecto"], "praca", "O intelecto de {papel} está atento.", "Examinar os detalhes do lugar"),
}

RACA_SUB = {
    "Povos clássicos": sem(["povo-classico"]),
    "Sangue lendário": sem(["sangue-lendario"]),
    "Noite, sonho e artifício": sem(["noite"]),
    "Felinos e aves": sem(["bestial", "felino-ave"]),
    "Cascos e chifres": sem(["bestial", "casco-chifre"]),
    "Caninos, roedores e ursos": sem(["bestial", "canino-roedor"]),
    "Escamados": sem(["escamado"]),
    "Goblinoides": sem(["goblinoide"]),
    "Artrópodes": sem(["artropode"]),
    "Elementais": sem(["elemental"]),
    "Florestas e fadas": sem(["floresta-fada"]),
    "Pedra e águas": sem(["pedra-agua"]),
}


# Palavras (sem acento, minúsculas, palavra inteira) que identificam o tipo de lugar pelo NOME do lugar do mundo.
# O motor só usa o gancho de um cenário se o lugar atual tiver uma dessas palavras no nome (princípio 4: nunca cria lugar).
LUGARES = {
    "ferraria": ["ferraria", "forja", "ferreiro", "ferrador"],
    "oficina": ["oficina", "atelie", "carpintaria", "marcenaria", "tecelagem", "curtume", "olaria"],
    "joalheria": ["joalheria", "joias", "ourivesaria", "lapidacao"],
    "taverna": ["taverna", "bar", "teatro", "palco", "cabare"],
    "fazenda": ["fazenda", "sitio", "granja", "pomar", "horta", "curral"],
    "trilha": ["trilha", "floresta", "bosque", "mata", "montanha", "serra", "deserto"],
    "estabulo": ["estabulo", "cocheira", "canil", "haras", "celeiro"],
    "campo-aberto": ["campo", "planicie", "pradaria", "descampado", "vale"],
    "porto": ["porto", "cais", "doca", "ancoradouro", "estaleiro", "praia"],
    "estalagem": ["estalagem", "hospedaria", "pousada", "albergue", "encruzilhada"],
    "biblioteca": ["biblioteca", "arquivo", "escola", "academia", "universidade", "escritorio"],
    "ruinas": ["ruinas", "ruina", "tumba", "cripta", "escavacao", "museu"],
    "obra": ["obra", "canteiro", "ponte", "aqueduto"],
    "casa-de-cura": ["hospital", "enfermaria", "sanatorio", "clinica", "hospicio"],
    "mercado": ["mercado", "bazar", "emporio", "armazem", "loja"],
    "tribunal": ["tribunal", "corte", "forum", "palacio", "camara"],
    "cidade": ["cidade", "vila", "aldeia", "povoado", "vilarejo", "bairro", "burgo"],
    "campo-de-treino": ["quartel", "arena", "coliseu", "caserna", "guarnicao"],
    "templo": ["templo", "igreja", "capela", "santuario", "catedral", "mosteiro", "abadia"],
    "beco": ["beco", "viela", "ruela", "esgoto", "submundo", "porao"],
    "muralha": ["muralha", "atalaia", "mirante", "bastiao"],
    "torre": ["torre", "observatorio", "laboratorio", "grimorio"],
    "feira": ["feira", "circo", "festival", "quermesse"],
    "praca": ["praca", "assembleia", "salao", "conselho"],
}


def vantagens_por_grupo(ids):
    sec, secoes = None, {}
    for linha in (PKG / "tracos.txt").read_text(encoding="utf-8").splitlines():
        m = re.match(r"# --- (.*?) ---", linha)
        if m:
            sec = m.group(1).strip()
            secoes[sec] = []
        elif sec and linha and not linha.startswith("#") and "|" in linha:
            secoes[sec].append(linha.split("|")[0])
    ligados, sem_entrada = {}, []
    for nome, tracos in secoes.items():
        if nome.startswith("pares de classe") or nome.startswith("Desvantagens gerais"):
            continue  # blocos gerais, não são grupo de classe/profissão
        if slug(nome) in ids:
            ligados[slug(nome)] = tracos
        else:
            sem_entrada.append(nome)
    return ligados, sem_entrada


def main():
    tax = json.loads((PKG / "taxonomia-criacao.json").read_text(encoding="utf-8"))
    ids = set(tax["classes"]) | set(tax["profissoes"])
    ligados, sem_entrada = vantagens_por_grupo(ids)
    saida = {
        "status": "proposto",
        "versao": 1,
        "data": "2026-11-26",
        "nota": "PF-02. Conteudo editorial proposto, aguardando revisao do autor. O texto nunca vira regra: so tags, cenario (tipo de lugar), gancho e botao. Id sem entrada = sem gancho. Gerado por tools/gerar_perfil_editorial.py.",
        "profissoes": {"subgrupos": PROF_SUB, "categorias": PROF_CAT, "excecoes": PROF_ID},
        "classes": {"subgrupos": CLS_SUB, "categorias": CLS_CAT, "excecoes": {}},
        "racas": {"subgrupos": RACA_SUB},
        "lugaresPorCenario": LUGARES,
        "vantagensPorGrupo": dict(sorted(ligados.items())),
        "gruposSemEntrada": sorted(sem_entrada),
    }
    (PKG / "perfil-editorial.json").write_text(json.dumps(saida, ensure_ascii=False, indent=1) + "\n", encoding="utf-8")
    print(len(PROF_SUB), len(CLS_SUB), len(RACA_SUB), len(ligados), len(sem_entrada))


if __name__ == "__main__":
    main()
