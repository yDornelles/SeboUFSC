import { useCallback, useEffect, useRef, useState } from 'react';

const API = 'http://localhost:8080/api';
const INTERVALO_MS = 3000; // atualização simples por polling (sem WebSocket)

const formatarHora = (data) =>
  new Date(data).toLocaleTimeString('pt-BR', { hour: '2-digit', minute: '2-digit' });

// "Hoje", "Ontem" ou a data completa: usado nos separadores entre os dias
const rotuloDia = (data) => {
  const d = new Date(data);
  const hoje = new Date();
  const ontem = new Date();
  ontem.setDate(hoje.getDate() - 1);
  if (d.toDateString() === hoje.toDateString()) return 'Hoje';
  if (d.toDateString() === ontem.toDateString()) return 'Ontem';
  return d.toLocaleDateString('pt-BR', { day: '2-digit', month: 'long', year: 'numeric' });
};

const RESULTADOS = {
  CONCLUIDA: { texto: '✔ Negociação concluída. Este chat foi encerrado.', cor: '#166534', fundo: '#dcfce7' },
  CANCELADA: { texto: '✖ Negociação cancelada. Os itens voltaram ao catálogo e este chat foi encerrado.', cor: '#991b1b', fundo: '#fee2e2' },
};

export default function ConversaChat({ usuario, chatId, onVoltar, onAtualizar }) {
  const meuId = usuario?.uid || usuario?.id;
  const [chat, setChat] = useState(null);
  const [mensagens, setMensagens] = useState([]);
  const [texto, setTexto] = useState('');
  const [erro, setErro] = useState('');
  const [enviando, setEnviando] = useState(false);
  const areaRef = useRef(null);

  const carregar = useCallback(async () => {
    try {
      const [resChat, resHist] = await Promise.all([
        fetch(`${API}/chats/${chatId}`),
        fetch(`${API}/chats/${chatId}/historico`),
      ]);
      const dadosChat = await resChat.json();
      if (!resChat.ok) throw new Error(dadosChat.mensagem || 'Erro ao buscar a conversa.');
      if (!resHist.ok) throw new Error('Erro ao carregar o histórico.');
      setChat(dadosChat);
      setMensagens(await resHist.json());
      setErro('');
    } catch (err) {
      setErro(err.message);
    }
  }, [chatId]);

  useEffect(() => {
    carregar();
    const intervalo = setInterval(carregar, INTERVALO_MS);
    return () => clearInterval(intervalo);
  }, [carregar]);

  // Rola só a área de mensagens (não a página inteira) quando chega mensagem nova
  useEffect(() => {
    const area = areaRef.current;
    if (area) area.scrollTop = area.scrollHeight;
  }, [mensagens.length]);

  const enviar = async (e) => {
    e.preventDefault();
    if (!texto.trim() || !chat?.ativo) return;
    setEnviando(true);
    try {
      const resposta = await fetch(`${API}/chats/${chatId}/mensagens`, {
        method: 'POST',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify({ usuarioId: meuId, msg: texto }),
      });
      if (!resposta.ok) {
        const dados = await resposta.json();
        throw new Error(dados.mensagem || 'Erro ao enviar a mensagem.');
      }
      setTexto('');
      await carregar();
    } catch (err) {
      setErro(err.message);
    } finally {
      setEnviando(false);
    }
  };

  // acao: 'finalizar' (deu tudo certo) ou 'cancelar' (houve algum problema)
  const encerrar = async (acao) => {
    const aviso = acao === 'finalizar'
      ? (ehVenda
          ? 'Confirma que a venda foi concluída (pagamento recebido e item entregue)? O item será marcado como vendido e o chat será encerrado.'
          : 'Confirma que a negociação deu certo? Os itens serão marcados como vendidos/trocados e o chat será encerrado.')
      : 'Cancelar a negociação devolve os itens ao catálogo, cancela a proposta para todos e encerra o chat. Deseja continuar?';
    if (!window.confirm(aviso)) return;

    try {
      const resposta = await fetch(`${API}/chats/${chatId}/${acao}`, {
        method: 'PUT',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify({ usuarioId: meuId }),
      });
      if (!resposta.ok) {
        const dados = await resposta.json();
        throw new Error(dados.mensagem || 'Erro ao encerrar a negociação.');
      }
      await carregar();
      onAtualizar?.();
    } catch (err) {
      setErro(err.message);
    }
  };

  const possoFinalizar = chat?.ativo && chat.itens.some((i) => i.usuarioId === meuId);
  const possoCancelar = chat?.ativo;
  const ehVenda = chat?.tipo === 'VENDA';
  const outros = chat?.participantes.filter((p) => p.id !== meuId) ?? [];
  const resultado = chat?.resultado ? RESULTADOS[chat.resultado] : null;
  const emblema = chat?.resultado === 'CONCLUIDA'
    ? { texto: 'Concluído', cor: '#166534', fundo: '#dcfce7' }
    : chat?.resultado === 'CANCELADA'
      ? { texto: 'Cancelado', cor: '#991b1b', fundo: '#fee2e2' }
      : { texto: 'Ativo', cor: '#1d4ed8', fundo: '#dbeafe' };

  return (
    <div style={{ maxWidth: '800px', margin: '0 auto', padding: '0 10px', fontFamily: 'sans-serif' }}>
      <button onClick={onVoltar} style={botaoVoltar}>← Todas as conversas</button>

      {erro && (
        <div style={{ padding: '10px', marginBottom: '12px', borderRadius: '6px', backgroundColor: '#fee2e2', color: '#991b1b', fontWeight: 'bold', textAlign: 'center' }}>
          ❌ {erro}
        </div>
      )}

      {!chat && !erro && <div style={{ textAlign: 'center', color: '#6b7280' }}>Carregando conversa...</div>}

      {chat && (
        <div style={moldura}>
          {/* Cabeçalho: com quem e os itens da negociação (foto e título) */}
          <div style={{ padding: '16px', borderBottom: '1px solid #e5e7eb', background: 'linear-gradient(180deg, #f8fafc 0%, #ffffff 100%)' }}>
            <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', gap: '8px' }}>
              <div style={{ display: 'flex', alignItems: 'center', gap: '10px', minWidth: 0 }}>
                <div style={{
                  width: '38px', height: '38px', borderRadius: '50%', flexShrink: 0,
                  backgroundColor: '#dbeafe', color: '#1d4ed8', fontWeight: 'bold', fontSize: '16px',
                  display: 'flex', alignItems: 'center', justifyContent: 'center',
                }}>
                  {(outros[0]?.nomeUsuario ?? '?').charAt(0).toUpperCase()}
                </div>
                <div style={{ minWidth: 0 }}>
                  <strong style={{ color: '#1f2937', fontSize: '16px', display: 'block', overflow: 'hidden', textOverflow: 'ellipsis', whiteSpace: 'nowrap' }}>
                    {outros.map((p) => `@${p.nomeUsuario}`).join(', ') || 'Negociação'}
                  </strong>
                  <span style={{ fontSize: '12px', color: '#6b7280' }}>{ehVenda ? 'Compra' : 'Proposta'} #{chat.propostaId}</span>
                </div>
              </div>
              <span style={{ fontSize: '11px', fontWeight: 'bold', padding: '3px 10px', borderRadius: '999px', color: emblema.cor, backgroundColor: emblema.fundo, flexShrink: 0 }}>
                {emblema.texto}
              </span>
            </div>

            <div style={{ fontSize: '11px', fontWeight: 'bold', letterSpacing: '0.5px', color: '#9ca3af', margin: '14px 0 8px 0' }}>
              ITENS DA NEGOCIAÇÃO
            </div>
            <div style={{ display: 'flex', alignItems: 'center', gap: '8px', overflowX: 'auto', paddingBottom: '4px' }}>
              {chat.itens.map((item, idx) => (
                <div key={item.id} style={{ display: 'flex', alignItems: 'center', gap: '8px', flex: '0 0 auto' }}>
                  {idx > 0 && (
                    <span style={{
                      width: '26px', height: '26px', borderRadius: '50%', backgroundColor: '#e5e7eb', color: '#6b7280',
                      display: 'flex', alignItems: 'center', justifyContent: 'center', fontSize: '14px', fontWeight: 'bold',
                    }}>
                      ⇄
                    </span>
                  )}
                  <div style={{
                    display: 'flex', alignItems: 'center', gap: '10px', backgroundColor: 'white',
                    border: '1px solid #e5e7eb', borderRadius: '10px', padding: '8px 12px 8px 8px',
                    boxShadow: '0 1px 2px rgba(0,0,0,0.05)',
                  }}>
                    <div style={{
                      width: '46px', height: '62px', borderRadius: '6px', overflow: 'hidden', flexShrink: 0,
                      backgroundColor: '#f3f4f6', boxShadow: '0 2px 4px rgba(0,0,0,0.15)',
                      display: 'flex', alignItems: 'center', justifyContent: 'center', fontSize: '9px', color: '#9ca3af',
                    }}>
                      {item.imagem ? (
                        <img src={item.imagem} alt={item.titulo} style={{ width: '100%', height: '100%', objectFit: 'cover' }} onError={(e) => { e.target.style.display = 'none'; }} />
                      ) : 'Sem img'}
                    </div>
                    <div style={{ maxWidth: '150px' }}>
                      <div style={{
                        fontWeight: 'bold', fontSize: '13px', color: '#1f2937', lineHeight: '1.25', overflowWrap: 'anywhere',
                        display: '-webkit-box', WebkitLineClamp: 2, WebkitBoxOrient: 'vertical', overflow: 'hidden',
                      }}>
                        {item.titulo}
                      </div>
                      <div style={{ fontSize: '12px', color: '#6b7280', marginTop: '3px' }}>
                        de <span style={{ color: '#1d4ed8', fontWeight: 'bold' }}>@{item.nomeProprietario}</span>
                      </div>
                    </div>
                  </div>
                </div>
              ))}
            </div>
          </div>

          {/* Histórico */}
          <div ref={areaRef} style={{ height: '380px', overflowY: 'auto', padding: '16px', backgroundColor: '#f9fafb', display: 'flex', flexDirection: 'column' }}>
            {mensagens.length === 0 && (
              <p style={{ color: '#6b7280', textAlign: 'center', margin: 'auto' }}>
                Nenhuma mensagem ainda. Comece a combinar a entrega!
              </p>
            )}
            {mensagens.map((m, idx) => {
              const anterior = mensagens[idx - 1];
              const minha = m.remetenteId === meuId;
              const novoDia = !anterior || new Date(anterior.dataHora).toDateString() !== new Date(m.dataHora).toDateString();
              const primeiraDoGrupo = novoDia || anterior.remetenteId !== m.remetenteId;

              return (
                <div key={m.id} style={{ display: 'flex', flexDirection: 'column' }}>
                  {novoDia && (
                    <div style={{ alignSelf: 'center', margin: '8px 0 14px 0', fontSize: '11px', fontWeight: 'bold', color: '#6b7280', backgroundColor: '#e5e7eb', borderRadius: '999px', padding: '3px 12px' }}>
                      {rotuloDia(m.dataHora)}
                    </div>
                  )}
                  <div style={{
                    alignSelf: minha ? 'flex-end' : 'flex-start',
                    maxWidth: '75%',
                    marginTop: primeiraDoGrupo && !novoDia ? '14px' : '4px',
                    backgroundColor: minha ? '#1d4ed8' : 'white',
                    color: minha ? 'white' : '#1f2937',
                    boxShadow: minha ? 'none' : '0 1px 2px rgba(0,0,0,0.1)',
                    borderRadius: '12px',
                    padding: '9px 12px',
                  }}>
                    {!minha && primeiraDoGrupo && (
                      <div style={{ fontSize: '12px', fontWeight: 'bold', color: '#1d4ed8', marginBottom: '6px' }}>
                        @{m.remetenteNome}
                      </div>
                    )}
                    <div style={{ display: 'flex', alignItems: 'flex-end', gap: '12px' }}>
                      <span style={{ flex: 1, fontSize: '14px', lineHeight: '1.4', whiteSpace: 'pre-wrap', overflowWrap: 'anywhere' }}>
                        {m.texto}
                      </span>
                      <span style={{ flexShrink: 0, fontSize: '10px', opacity: 0.65 }}>
                        {formatarHora(m.dataHora)}
                      </span>
                    </div>
                  </div>
                </div>
              );
            })}
          </div>

          {/* Encerrar a negociação: deu certo ou deu problema */}
          {chat.ativo && (
            <div style={{ display: 'flex', alignItems: 'center', justifyContent: 'space-between', flexWrap: 'wrap', gap: '8px', padding: '10px 16px', borderTop: '1px solid #e5e7eb', backgroundColor: 'white' }}>
              <span style={{ fontSize: '13px', color: '#6b7280' }}>Já combinaram tudo?</span>
              <div style={{ display: 'flex', gap: '8px' }}>
                {possoFinalizar && (
                  <button onClick={() => encerrar('finalizar')} style={{ ...botaoPequeno, backgroundColor: '#166534', color: 'white', border: '1px solid #166534' }}>
                    {ehVenda ? '✔ Venda concluída' : '✔ Deu certo, finalizar'}
                  </button>
                )}
                {possoCancelar && (
                  <button onClick={() => encerrar('cancelar')} style={{ ...botaoPequeno, backgroundColor: 'white', color: '#b91c1c', border: '1px solid #b91c1c' }}>
                    ✖ Cancelar negociação
                  </button>
                )}
              </div>
            </div>
          )}

          {/* Envio ou resultado final */}
          {chat.ativo ? (
            <form onSubmit={enviar} style={{ display: 'flex', gap: '8px', padding: '12px 16px', borderTop: '1px solid #e5e7eb' }}>
              <input
                value={texto}
                onChange={(e) => setTexto(e.target.value)}
                placeholder="Digite sua mensagem..."
                maxLength={1000}
                style={{ flex: 1, padding: '12px', borderRadius: '8px', border: '1px solid #d1d5db', fontSize: '15px' }}
              />
              <button type="submit" disabled={enviando || !texto.trim()} style={{ ...botao, backgroundColor: '#1d4ed8' }}>
                Enviar
              </button>
            </form>
          ) : (
            <div style={{ padding: '14px', borderTop: '1px solid #e5e7eb', backgroundColor: resultado?.fundo ?? '#e5e7eb', color: resultado?.cor ?? '#374151', textAlign: 'center', fontWeight: 'bold', fontSize: '14px' }}>
              {resultado?.texto ?? 'Este chat foi encerrado.'}
            </div>
          )}
        </div>
      )}
    </div>
  );
}

const moldura = {
  backgroundColor: 'white',
  borderRadius: '12px',
  boxShadow: '0 4px 6px rgba(0,0,0,0.1)',
  overflow: 'hidden',
};

const botao = {
  color: 'white',
  border: 'none',
  borderRadius: '8px',
  padding: '12px 20px',
  fontWeight: 'bold',
  fontSize: '15px',
  cursor: 'pointer',
};

const botaoPequeno = {
  borderRadius: '8px',
  padding: '8px 14px',
  fontWeight: 'bold',
  fontSize: '13px',
  cursor: 'pointer',
};

const botaoVoltar = {
  backgroundColor: 'white',
  color: '#1d4ed8',
  border: '1px solid #1d4ed8',
  borderRadius: '6px',
  padding: '8px 14px',
  fontWeight: 'bold',
  cursor: 'pointer',
  marginBottom: '16px',
};
