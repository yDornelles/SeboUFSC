import { useState, useEffect } from 'react';
import { onAuthStateChanged, signOut } from 'firebase/auth';
import { auth } from './firebase';

import CadastroItem from './telas/CadastroItem';
import ListaItens from './telas/ListaItens';
import LoginUsuario from './telas/LoginUsuario';
import CadastroUsuario from './telas/CadastroUsuario';
import PerfilUsuario from './telas/PerfilUsuario';
import EditarItem from './telas/EditarItem'; 
import Propostas from './telas/Propostas';
import Notificacoes from './telas/Notificacoes';
import Chat from './telas/Chat';
import ConversaChat from './telas/ConversaChat';
import useContadores from './hooks/useContadores';

function App() {
  const [usuario, setUsuario] = useState(null);
  const [carregando, setCarregando] = useState(true);
  const [abaAtiva, setAbaAtiva] = useState('lista');
  const [abaAuth, setAbaAuth] = useState('login'); // 'login' ou 'cadastro'
  const [itemParaEditar, setItemParaEditar] = useState(null); 
  const [perfilIdAlvo, setPerfilIdAlvo] = useState(null); 
  const [propostaIdAlvo, setPropostaIdAlvo] = useState(null);
  const [chatIdAlvo, setChatIdAlvo] = useState(null);

  // Selos das abas: notificações não lidas e propostas aguardando resposta do usuário
  const { naoLidas, pendentes, recarregar: recarregarContadores } = useContadores(usuario?.uid);

  // Monitora o estado da autenticação no Firebase
  useEffect(() => {
    const unsubscribe = onAuthStateChanged(auth, (user) => {
      setUsuario(user);
      setCarregando(false);
    });

    return () => unsubscribe();
  }, []);

  // Remove a margem padrão de 8px do navegador (faixa branca em volta do site)
  useEffect(() => {
    document.body.style.margin = '0';
    document.body.style.backgroundColor = '#f3f4f6';
  }, []);

  // Função para fazer logout
  const handleLogout = async () => {
    await signOut(auth);
  };

  // Abre a conversa de uma negociação (usado pela proposta, pelo chat e pela compra de um item)
  const abrirChat = (chatId) => {
    setChatIdAlvo(chatId);
    setAbaAtiva('chat');
  };

  // Renderiza a tela de acordo com a aba ativa
  const renderizarTelaAtiva = () => {
    switch (abaAtiva) {
      case 'cadastro':
        return <CadastroItem usuario={usuario} />;
      case 'perfil':
        return (
          <PerfilUsuario 
            usuarioLogado={usuario} 
            perfilId={perfilIdAlvo} 
            onEditarItem={(id) => {
              setItemParaEditar(id);
              setAbaAtiva('editar');
            }} 
            onVerPerfil={(idDono) => {
              setPerfilIdAlvo(idDono);
              setAbaAtiva('perfil');
            }}
            onAbrirChat={abrirChat}
            onAtualizar={recarregarContadores}
          />
        );
      case 'propostas':
        return (
          <Propostas
            usuario={usuario}
            propostaIdAlvo={propostaIdAlvo}
            onAtualizar={recarregarContadores}
            onAbrirChat={abrirChat}
          />
        );
      case 'chat':
        return chatIdAlvo != null ? (
          <ConversaChat
            usuario={usuario}
            chatId={chatIdAlvo}
            onVoltar={() => setChatIdAlvo(null)}
            onAtualizar={recarregarContadores}
          />
        ) : (
          <Chat
            usuario={usuario}
            onAbrirChat={(chatId) => setChatIdAlvo(chatId)}
          />
        );
      case 'notificacoes':
        return (
          <Notificacoes
            usuario={usuario}
            onAtualizar={recarregarContadores}
            onAbrirProposta={(id) => {
              setPropostaIdAlvo(id);
              setAbaAtiva('propostas');
            }}
            onVerPerfil={(idDono) => { // <-- ADICIONADO AQUI: Permite abrir o perfil direto da notificação
              setPerfilIdAlvo(idDono);
              setAbaAtiva('perfil');
            }}
          />
        );
      case 'editar':
        return (
          <EditarItem 
            usuario={usuario} 
            itemId={itemParaEditar} 
            onVoltar={() => {
              setPerfilIdAlvo(null);
              setAbaAtiva('perfil');
            }} 
          />
        );
      case 'lista':
      default:
        return (
          <ListaItens 
            usuario={usuario} 
            onVerPerfil={(idDono) => {
              setPerfilIdAlvo(idDono);
              setAbaAtiva('perfil');
            }}
            onAbrirChat={abrirChat}
            onAtualizar={recarregarContadores}
          />
        );
    }
  };

  // Tela de carregamento simples enquanto verifica a sessão
  if (carregando) {
    return (
      <div style={{ display: 'flex', justifyContent: 'center', alignItems: 'center', minHeight: '100vh', fontFamily: 'sans-serif' }}>
        <p>Carregando...</p>
      </div>
    );
  }

  // 1. SE O USUÁRIO NÃO ESTIVER LOGADO: Exibe telas de Login / Criar Conta
  if (!usuario) {
    return (
      <div style={{ backgroundColor: '#f3f4f6', minHeight: '100vh', padding: '40px 20px', fontFamily: 'sans-serif' }}>
        <nav style={{ display: 'flex', justifyContent: 'center', gap: '10px', marginBottom: '30px' }}>
          <button
            onClick={() => setAbaAuth('login')}
            style={{
              padding: '10px 20px',
              borderRadius: '8px',
              border: 'none',
              fontWeight: 'bold',
              cursor: 'pointer',
              backgroundColor: abaAuth === 'login' ? '#1d4ed8' : 'white',
              color: abaAuth === 'login' ? 'white' : '#374151',
              boxShadow: '0 2px 4px rgba(0,0,0,0.1)'
            }}
          >
            Entrar
          </button>
          <button
            onClick={() => setAbaAuth('cadastro')}
            style={{
              padding: '10px 20px',
              borderRadius: '8px',
              border: 'none',
              fontWeight: 'bold',
              cursor: 'pointer',
              backgroundColor: abaAuth === 'cadastro' ? '#1d4ed8' : 'white',
              color: abaAuth === 'cadastro' ? 'white' : '#374151',
              boxShadow: '0 2px 4px rgba(0,0,0,0.1)'
            }}
          >
            Criar Conta
          </button>
        </nav>

        {abaAuth === 'login' ? <LoginUsuario /> : <CadastroUsuario />}
      </div>
    );
  }

  // 2. SE O USUÁRIO ESTIVER LOGADO: Exibe o sistema principal
  const botoesAba = [
    { id: 'lista', titulo: 'Catálogo' },
    { id: 'cadastro', titulo: 'Cadastrar Item' },
    { id: 'propostas', titulo: 'Propostas', selo: pendentes },
    { id: 'chat', titulo: 'Chat' },
    { id: 'notificacoes', titulo: 'Notificações', selo: naoLidas },
    { id: 'perfil', titulo: 'Meu Perfil' }
  ];

  return (
    <div style={{ backgroundColor: '#f3f4f6', minHeight: '100vh', fontFamily: 'sans-serif' }}>
      <header style={{
        backgroundColor: 'white',
        boxShadow: '0 1px 3px rgba(0,0,0,0.12)',
        position: 'sticky',
        top: 0,
        zIndex: 50,
      }}>
        <div style={{
          maxWidth: '1100px',
          margin: '0 auto',
          padding: '10px 20px',
          display: 'flex',
          alignItems: 'center',
          gap: '16px',
        }}>
          <div style={{ display: 'flex', alignItems: 'center', gap: '10px', flexShrink: 0, marginRight: '28px' }}>
            <strong style={{ color: '#1d4ed8', fontSize: '18px', whiteSpace: 'nowrap' }}>Sebo UFSC</strong>
          </div>

          <nav style={{ display: 'flex', alignItems: 'center', gap: '4px', flex: 1, minWidth: 0, overflowX: 'auto' }}>
            {botoesAba.map((aba) => (
              <button
                key={aba.id}
                onClick={() => {
                  if (aba.id === 'perfil') {
                    setPerfilIdAlvo(null);
                  }
                  if (aba.id === 'propostas') {
                    setPropostaIdAlvo(null);
                  }
                  if (aba.id === 'chat') {
                    setChatIdAlvo(null);
                  }
                  setAbaAtiva(aba.id);
                  setItemParaEditar(null);
                }}
                style={{
                  display: 'flex',
                  alignItems: 'center',
                  gap: '8px',
                  padding: '8px 14px',
                  borderRadius: '8px',
                  border: 'none',
                  fontWeight: 'bold',
                  fontSize: '14px',
                  whiteSpace: 'nowrap',
                  cursor: 'pointer',
                  backgroundColor: abaAtiva === aba.id ? '#1d4ed8' : 'transparent',
                  color: abaAtiva === aba.id ? 'white' : '#4b5563',
                }}
              >
                {aba.titulo}
                {aba.selo > 0 && (
                  <span style={{
                    backgroundColor: '#dc2626',
                    color: 'white',
                    borderRadius: '999px',
                    padding: '1px 7px',
                    fontSize: '11px',
                  }}>
                    {aba.selo}
                  </span>
                )}
              </button>
            ))}
          </nav>

          {/* Botão de Sair */}
          <button
            onClick={handleLogout}
            style={{
              padding: '8px 14px',
              borderRadius: '8px',
              border: '1px solid #fca5a5',
              backgroundColor: 'white',
              color: '#dc2626',
              fontWeight: 'bold',
              fontSize: '14px',
              cursor: 'pointer',
              flexShrink: 0,
            }}
          >
            Sair
          </button>
        </div>
      </header>

      {/* Renderização dinâmica do componente com as props atualizadas */}
      <main style={{ padding: '30px 20px 40px 20px' }}>
        {renderizarTelaAtiva()}
      </main>
    </div>
  );
}

export default App;