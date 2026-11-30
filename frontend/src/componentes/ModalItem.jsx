import { useState, useEffect } from 'react';

export default function ModalItem({ item, onClose, usuarioLogado, onVerPerfil, onAbrirChat, onAtualizar }) {
  const [mensagem, setMensagem] = useState({ texto: '', erro: false });
  const [carregando, setCarregando] = useState(false);
  const [jaTemInteresse, setJaTemInteresse] = useState(false);
  const [imagemFalhou, setImagemFalhou] = useState(false);
  const [comprando, setComprando] = useState(false);
  const [chatDaCompra, setChatDaCompra] = useState(null); // id do chat liberado após a compra
  const [statusLocal, setStatusLocal] = useState(item?.status);

  if (!item) return null;

  const idUsuarioAtual = usuarioLogado?.uid || usuarioLogado?.id;
  const ehDonoDoItem = idUsuarioAtual === item.usuarioId;
  // Compra só para itens à venda (só venda ou troca e venda) que ainda estão disponíveis
  const aceitaVenda = item.opcaoNegocio === 'SO_VENDA' || item.opcaoNegocio === 'TROCA_E_VENDA';
  const podeComprar = !ehDonoDoItem && aceitaVenda && statusLocal === 'DISPONIVEL';

  // Verifica se o item já está na lista de interesses do usuário ao abrir o modal
  useEffect(() => {
    const verificarInteresse = async () => {
      if (!idUsuarioAtual) return;
      try {
        const resposta = await fetch(`http://localhost:8080/api/interesses/listar/${idUsuarioAtual}`);
        if (resposta.ok) {
          const interesses = await resposta.json();
          const encontrado = interesses.some((i) => i.id === item.id);
          setJaTemInteresse(encontrado);
        }
      } catch (err) {
        console.error('Erro ao verificar interesses', err);
      }
    };

    verificarInteresse();
  }, [idUsuarioAtual, item.id]);

  const formatarPreco = (valor, opcao) => {
    if (opcao === 'SO_TROCA') return 'Troca';
    if (!valor) return 'R$ 0,00';
    return `R$ ${Number(valor).toFixed(2).replace('.', ',')}`;
  };

  const formatarTipoMidia = (midia) => {
    if (!midia) return '';
    const mapa = {
      LIVRO: 'Livro',
      HQ: 'HQ',
      MANGA: 'Mangá',
      REVISTA: 'Revista',
      CD: 'CD',
      DVD: 'DVD',
      VINIL: 'Vinil'
    };
    return mapa[midia] || midia.charAt(0) + midia.slice(1).toLowerCase();
  };

  const formatarConservacao = (conservacao) => {
    if (!conservacao) return '';
    const mapa = {
      NOVO: 'Novo',
      SEMI_NOVO: 'Seminovo',
      USADO: 'Usado',
      DANIFICADO: 'Danificado'
    };
    return mapa[conservacao] || conservacao.replace('_', ' ').toLowerCase();
  };

  const formatarStatus = (status) => {
    const mapa = {
      RESERVADO_PARA_VENDA: 'reservado para venda',
      RESERVADO_PARA_TROCA: 'reservado para troca',
      VENDIDO: 'vendido',
      TROCADO: 'trocado',
      REMOVIDO: 'removido'
    };
    return mapa[status] || status.toLowerCase();
  };

  const formatarOpcaoNegocio = (opcao) => {
    if (!opcao) return '';
    const mapa = {
      SO_VENDA: 'Apenas Venda',
      SO_TROCA: 'Apenas Troca',
      TROCA_E_VENDA: 'Troca e Venda'
    };
    return mapa[opcao] || opcao.replace('_', ' ').toLowerCase();
  };

  const handleToggleInteresse = async () => {
    if (!idUsuarioAtual) {
      setMensagem({ texto: 'Você precisa estar logado para gerenciar interesses.', erro: true });
      return;
    }

    setCarregando(true);
    setMensagem({ texto: '', erro: false });

    try {
      if (jaTemInteresse) {
        // --- REMOVER INTERESSE ---
        const response = await fetch(`http://localhost:8080/api/interesses/remover/${idUsuarioAtual}/${item.id}`, {
          method: 'DELETE'
        });
        const dados = await response.json();
        if (!response.ok) throw new Error(dados.mensagem || 'Erro ao remover dos interesses.');
        
        setJaTemInteresse(false);
        setMensagem({ texto: '🗑️ Item removido dos interesses.', erro: false });
      } else {
        // --- ADICIONAR INTERESSE ---
        const response = await fetch('http://localhost:8080/api/interesses/adicionar', {
          method: 'POST',
          headers: { 'Content-Type': 'application/json' },
          body: JSON.stringify({ usuarioId: idUsuarioAtual, itemId: item.id })
        });
        const dados = await response.json();
        if (!response.ok) throw new Error(dados.mensagem || 'Erro ao adicionar aos interesses.');
        
        setJaTemInteresse(true);
        setMensagem({ texto: '✅ ' + dados.mensagem, erro: false });
      }
    } catch (erro) {
      setMensagem({ texto: '❌ ' + erro.message, erro: true });
    } finally {
      setCarregando(false);
    }
  };

  const handleComprar = async () => {
    if (!idUsuarioAtual) {
      setMensagem({ texto: 'Você precisa estar logado para comprar.', erro: true });
      return;
    }

    setComprando(true);
    setMensagem({ texto: '', erro: false });

    try {
      // Compra = proposta com um único item, entre o comprador e o dono do item
      const response = await fetch('http://localhost:8080/api/propostas/criar', {
        method: 'POST',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify({ itemIds: [item.id], participanteIds: [idUsuarioAtual, item.usuarioId] })
      });
      const dados = await response.json();
      if (!response.ok) throw new Error(dados.mensagem || 'Erro ao solicitar a compra.');

      setStatusLocal('RESERVADO_PARA_VENDA');
      setChatDaCompra(dados.chatId);
      setMensagem({
        texto: '✅ Item reservado para você! O vendedor foi notificado. Use o chat para combinar pagamento e entrega.',
        erro: false
      });
      onAtualizar?.();
    } catch (erro) {
      setMensagem({ texto: '❌ ' + erro.message, erro: true });
    } finally {
      setComprando(false);
    }
  };

  return (
    <div style={modalOverlayStyle} onClick={onClose}>
      <div style={modalContentStyle} onClick={(e) => e.stopPropagation()}>
        <button style={closeButtonStyle} onClick={onClose}>✖</button>
        
        <div style={{ display: 'flex', flexWrap: 'wrap', gap: '20px' }}>
          <div style={{ flex: '1 1 250px', display: 'flex', justifyContent: 'center', alignItems: 'flex-start' }}>
            {/* Caixa de tamanho padrão (5:7): todas as capas ficam do mesmo tamanho */}
            <div style={{
              width: '100%', maxWidth: '250px', aspectRatio: '5 / 7', borderRadius: '8px', overflow: 'hidden',
              backgroundColor: '#f3f4f6', boxShadow: '0 4px 6px rgba(0,0,0,0.1)',
              display: 'flex', alignItems: 'center', justifyContent: 'center', color: '#9ca3af', fontSize: '14px',
            }}>
              {item.imagem && !imagemFalhou ? (
                <img
                  src={item.imagem}
                  alt={item.titulo}
                  style={{ width: '100%', height: '100%', objectFit: 'cover', display: 'block' }}
                  onError={() => setImagemFalhou(true)}
                />
              ) : (
                'Sem imagem'
              )}
            </div>
          </div>

          <div style={{ flex: '2 1 300px', minWidth: 0 }}>
            <h2 style={{ margin: '0 0 5px 0', color: '#1f2937', overflowWrap: 'anywhere', paddingRight: '30px' }}>{item.titulo}</h2>
            
            <p style={{ margin: '0 0 10px 0', color: '#4b5563', fontSize: '16px', overflowWrap: 'anywhere' }}>
              {item.autor} {item.editora && `- ${item.editora}`}
            </p>

            {/* Nome do proprietário clicável que abre o perfil */}
            <div style={{ marginBottom: '20px' }}>
              <span style={{ fontSize: '14px', color: '#6b7280' }}>Anunciado por: </span>
              <button 
                onClick={() => {
                  onClose();
                  if (onVerPerfil) {
                    onVerPerfil(item.usuarioId);
                  }
                }}
                style={{
                  background: 'none', border: 'none', color: '#1d4ed8',
                  fontWeight: 'bold', fontSize: '15px', cursor: 'pointer',
                  padding: 0, textDecoration: 'underline'
                }}
              >
                @{item.nomeProprietario || 'Usuário'}
              </button>
            </div>

            <div style={{ display: 'grid', gridTemplateColumns: '1fr 1fr', gap: '15px', marginBottom: '20px', backgroundColor: '#f9fafb', padding: '15px', borderRadius: '8px' }}>
              <div>
                <span style={labelStyle}>Mídia</span>
                <span style={valorStyle}>{formatarTipoMidia(item.tipoMidia)}</span>
              </div>
              <div>
                <span style={labelStyle}>Conservação</span>
                <span style={valorStyle}>{formatarConservacao(item.estadoConservacao)}</span>
              </div>
              <div>
                <span style={labelStyle}>Negociação</span>
                <span style={valorStyle}>{formatarOpcaoNegocio(item.opcaoNegocio)}</span>
              </div>
              <div>
                <span style={labelStyle}>Preço</span>
                <span style={{...valorStyle, color: '#16a34a', fontWeight: 'bold'}}>
                  {formatarPreco(item.preco, item.opcaoNegocio)}
                </span>
              </div>
            </div>

            <div style={{ marginBottom: '20px' }}>
              <span style={labelStyle}>Descrição</span>
              <p style={{
                margin: '5px 0 0 0', color: '#4b5563', lineHeight: '1.5',
                whiteSpace: 'pre-wrap', overflowWrap: 'anywhere',
                maxHeight: '160px', overflowY: 'auto', paddingRight: '6px',
              }}>
                {item.descricao || 'Nenhuma descrição informada pelo proprietário.'}
              </p>
            </div>

            {mensagem.texto && (
              <div style={{ 
                padding: '10px', marginBottom: '15px', borderRadius: '6px', fontWeight: 'bold', textAlign: 'center',
                backgroundColor: mensagem.erro ? '#fee2e2' : '#dcfce7',
                color: mensagem.erro ? '#991b1b' : '#166534'
              }}>
                {mensagem.texto}
              </div>
            )}

            {!ehDonoDoItem ? (
              <div style={{ display: 'flex', flexDirection: 'column', gap: '10px' }}>
                {chatDaCompra != null && (
                  <button
                    onClick={() => { onClose(); onAbrirChat?.(chatDaCompra); }}
                    style={{ ...botaoModalStyle, backgroundColor: '#166534' }}
                  >
                    💬 Ir para o chat com o vendedor
                  </button>
                )}

                {podeComprar && (
                  <button
                    onClick={handleComprar}
                    disabled={comprando || carregando}
                    style={{ ...botaoModalStyle, backgroundColor: '#166534', cursor: comprando ? 'not-allowed' : 'pointer' }}
                  >
                    {comprando ? 'Reservando...' : `Comprar por ${formatarPreco(item.preco, item.opcaoNegocio)}`}
                  </button>
                )}

                {!podeComprar && chatDaCompra == null && statusLocal && statusLocal !== 'DISPONIVEL' && (
                  <div style={{ padding: '12px', textAlign: 'center', backgroundColor: '#fef3c7', color: '#92400e', borderRadius: '6px', fontWeight: 'bold' }}>
                    Este item não está mais disponível ({formatarStatus(statusLocal)}).
                  </div>
                )}

                <button
                  onClick={handleToggleInteresse}
                  disabled={carregando}
                  style={{
                    ...botaoModalStyle,
                    cursor: carregando ? 'not-allowed' : 'pointer',
                    backgroundColor: jaTemInteresse ? '#dc2626' : '#1d4ed8',
                  }}
                >
                  {carregando ? 'Processando...' : (jaTemInteresse ? 'Remover Interesse' : 'Manifestar Interesse')}
                </button>
              </div>
            ) : (
              <div style={{ padding: '12px', textAlign: 'center', backgroundColor: '#f3f4f6', color: '#6b7280', borderRadius: '6px', fontWeight: 'bold' }}>
                Este item pertence a você.
              </div>
            )}
          </div>
        </div>
      </div>
    </div>
  );
}

const modalOverlayStyle = { position: 'fixed', top: 0, left: 0, right: 0, bottom: 0, backgroundColor: 'rgba(0, 0, 0, 0.6)', display: 'flex', justifyContent: 'center', alignItems: 'center', padding: '20px', zIndex: 1000 };
const modalContentStyle = { backgroundColor: 'white', padding: '30px', borderRadius: '12px', maxWidth: '750px', width: '100%', maxHeight: '90vh', overflowY: 'auto', position: 'relative', boxShadow: '0 20px 25px -5px rgba(0, 0, 0, 0.1), 0 10px 10px -5px rgba(0, 0, 0, 0.04)' };
const botaoModalStyle = { width: '100%', padding: '12px', color: 'white', border: 'none', borderRadius: '6px', fontWeight: 'bold', fontSize: '16px', transition: 'background-color 0.2s' };
const closeButtonStyle = { position: 'absolute', top: '15px', right: '15px', background: 'none', border: 'none', fontSize: '20px', color: '#6b7280', cursor: 'pointer' };
const labelStyle = { display: 'block', fontSize: '12px', color: '#6b7280', textTransform: 'uppercase', fontWeight: 'bold' };
const valorStyle = { display: 'block', fontSize: '16px', color: '#1f2937', marginTop: '2px' };