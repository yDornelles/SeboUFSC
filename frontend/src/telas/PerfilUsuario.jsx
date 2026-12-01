import { useState, useEffect } from 'react';
import { deleteUser } from 'firebase/auth';
import { auth } from '../firebase';
import CartaoItem from '../componentes/CartaoItem';
import ModalItem from '../componentes/ModalItem'; 

export default function PerfilUsuario({ usuarioLogado, perfilId, onEditarItem, onVerPerfil, onAbrirChat, onAtualizar }) {
  const [usuario, setUsuario] = useState(null);
  const [interesses, setInteresses] = useState([]);
  const [meusItens, setMeusItens] = useState([]); 
  const [editando, setEditando] = useState(false);
  const [itemSelecionado, setItemSelecionado] = useState(null); 
  
  const [formData, setFormData] = useState({
    nome: '',
    sobrenome: '',
    nomeUsuario: ''
  });

  const [mensagem, setMensagem] = useState('');
  const [erro, setErro] = useState('');
  const [carregando, setCarregando] = useState(true);

  const idAlvo = perfilId || usuarioLogado?.uid || usuarioLogado?.id;
  const ehProprioPerfil = usuarioLogado && (usuarioLogado.uid === idAlvo || usuarioLogado.id === idAlvo);

  useEffect(() => {
    if (idAlvo) {
      carregarDadosPerfil();
    }
  }, [idAlvo]);

  const handleExcluirItem = async (item) => {
    if (!window.confirm(`Excluir "${item.titulo}"? Propostas pendentes com esse item serão canceladas. Essa ação não pode ser desfeita.`)) {
      return;
    }
    setErro('');
    setMensagem('');
    try {
      const resposta = await fetch(
        `http://localhost:8080/api/itens/${item.id}?usuarioId=${idAlvo}`,
        { method: 'DELETE' }
      );
      const dados = await resposta.json();
      if (!resposta.ok) throw new Error(dados.mensagem || 'Erro ao excluir o item.');
      setMeusItens((atuais) => atuais.filter((i) => i.id !== item.id));
      setInteresses((atuais) => atuais.filter((i) => i.id !== item.id));
      setMensagem(dados.mensagem || 'Item excluído com sucesso!');
    } catch (err) {
      setErro(err.message);
    }
  };

  const carregarDadosPerfil = async () => {
    setCarregando(true);
    try {
      const resUsuario = await fetch(`http://localhost:8080/api/usuarios/${idAlvo}`);
      if (!resUsuario.ok) throw new Error('Erro ao carregar dados do usuário.');
      const dadosUsuario = await resUsuario.json();
      setUsuario(dadosUsuario);
      setFormData({
        nome: dadosUsuario.nome || '',
        sobrenome: dadosUsuario.sobrenome || '',
        nomeUsuario: dadosUsuario.nomeUsuario || ''
      });

      const resMeusItens = await fetch(`http://localhost:8080/api/itens/usuario/${idAlvo}`);
      if (resMeusItens.ok) {
        const dadosMeusItens = await resMeusItens.json();
        setMeusItens(dadosMeusItens);
      }

      const resInteresses = await fetch(`http://localhost:8080/api/interesses/listar/${idAlvo}`);
      if (resInteresses.ok) {
        const dadosInteresses = await resInteresses.json();
        setInteresses(dadosInteresses);
      }
    } catch (err) {
      setErro(err.message);
    } finally {
      setCarregando(false);
    }
  };

  const handleChange = (e) => {
    setFormData({ ...formData, [e.target.name]: e.target.value });
  };

  const handleSalvarEdicao = async (e) => {
    e.preventDefault();
    setMensagem('');
    setErro('');

    try {
      const response = await fetch('http://localhost:8080/api/usuarios/atualizar', {
        method: 'PUT',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify({
          id: idAlvo,
          ...formData,
          email: usuario.email,
        })
      });

      const dados = await response.json();

      if (!response.ok) {
        throw new Error(dados.mensagem || 'Erro ao atualizar perfil.');
      }

      setMensagem(dados.mensagem || 'Perfil atualizado com sucesso!');
      setEditando(false);
      carregarDadosPerfil();
    } catch (err) {
      setErro(err.message);
    }
  };

  const handleExcluirConta = async () => {
    if (!window.confirm('Tem certeza que deseja excluir sua conta? Esta ação não pode ser desfeita.')) {
      return;
    }

    try {
      const response = await fetch(`http://localhost:8080/api/usuarios/deletar/${idAlvo}`, {
        method: 'DELETE'
      });

      const dados = await response.json();

      if (!response.ok) {
        throw new Error(dados.mensagem || 'Erro ao excluir conta no servidor.');
      }

      if (auth.currentUser) {
        await deleteUser(auth.currentUser);
      }
    } catch (err) {
      setErro(err.message);
    }
  };

  if (carregando) return <div style={{ textAlign: 'center', padding: '40px' }}>Carregando perfil...</div>;
  if (erro && !usuario) return <div style={{ textAlign: 'center', padding: '40px', color: '#991b1b' }}>❌ {erro}</div>;

  return (
    <div style={{ maxWidth: '1000px', margin: '0 auto', padding: '20px', fontFamily: 'sans-serif' }}>
      
      <div style={{ backgroundColor: 'white', padding: '30px', borderRadius: '12px', boxShadow: '0 4px 6px rgba(0,0,0,0.1)', marginBottom: '30px' }}>
        <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', marginBottom: '20px' }}>
          <h2 style={{ margin: 0, color: '#1f2937' }}>Perfil de @{usuario?.nomeUsuario}</h2>
          {ehProprioPerfil && !editando && (
            <button 
              onClick={() => setEditando(true)}
              style={{ backgroundColor: '#1d4ed8', color: 'white', border: 'none', padding: '8px 16px', borderRadius: '6px', cursor: 'pointer', fontWeight: 'bold' }}
            >
              Editar Perfil
            </button>
          )}
        </div>

        {mensagem && <div style={{ padding: '10px', marginBottom: '15px', backgroundColor: '#dcfce7', color: '#166534', borderRadius: '6px', fontWeight: 'bold' }}>✅ {mensagem}</div>}
        {erro && <div style={{ padding: '10px', marginBottom: '15px', backgroundColor: '#fee2e2', color: '#991b1b', borderRadius: '6px', fontWeight: 'bold' }}>❌ {erro}</div>}

        {!editando ? (
          <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(200px, 1fr))', gap: '15px', color: '#4b5563' }}>
            <div><strong>Nome:</strong> {usuario?.nome} {usuario?.sobrenome}</div>
            <div><strong>E-mail:</strong> {usuario?.email}</div>
          </div>
        ) : (
          <form onSubmit={handleSalvarEdicao}>
            <div style={{ display: 'flex', gap: '15px', marginBottom: '15px' }}>
              <div style={{ flex: 1 }}>
                <label style={{ display: 'block', fontWeight: 'bold', marginBottom: '5px' }}>Nome</label>
                <input type="text" name="nome" value={formData.nome} onChange={handleChange} required style={inputStyle} />
              </div>
              <div style={{ flex: 1 }}>
                <label style={{ display: 'block', fontWeight: 'bold', marginBottom: '5px' }}>Sobrenome</label>
                <input type="text" name="sobrenome" value={formData.sobrenome} onChange={handleChange} required style={inputStyle} />
              </div>
            </div>
            <label style={{ display: 'block', fontWeight: 'bold', marginBottom: '5px' }}>Nome de Usuário (@)</label>
            <input type="text" name="nomeUsuario" value={formData.nomeUsuario} onChange={handleChange} required style={inputStyle} />
            
            <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', marginTop: '15px' }}>
              <div style={{ display: 'flex', gap: '10px' }}>
                <button type="submit" style={{ backgroundColor: '#166534', color: 'white', border: 'none', padding: '10px 20px', borderRadius: '6px', cursor: 'pointer', fontWeight: 'bold' }}>Salvar</button>
                <button type="button" onClick={() => setEditando(false)} style={{ backgroundColor: '#6b7280', color: 'white', border: 'none', padding: '10px 20px', borderRadius: '6px', cursor: 'pointer', fontWeight: 'bold' }}>Cancelar</button>
              </div>
              
              <button 
                type="button" 
                onClick={handleExcluirConta}
                style={{ backgroundColor: '#dc2626', color: 'white', border: 'none', padding: '10px 20px', borderRadius: '6px', cursor: 'pointer', fontWeight: 'bold' }}
              >
                Excluir Conta
              </button>
            </div>
          </form>
        )}
      </div>

      <div style={{ backgroundColor: 'white', padding: '30px', borderRadius: '12px', boxShadow: '0 4px 6px rgba(0,0,0,0.1)', marginBottom: '30px' }}>
        <h3 style={{ marginTop: 0, color: '#1f2937', marginBottom: '20px' }}>Meu Acervo ({meusItens.length})</h3>
        
        {meusItens.length === 0 ? (
          <p style={{ color: '#6b7280' }}>Nenhum item cadastrado no acervo.</p>
        ) : (
          <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fill, minmax(220px, 1fr))', gap: '20px' }}>
            {meusItens.map((item) => (
              <div key={item.id} style={{ position: 'relative' }}>
                <div 
                  onClick={() => setItemSelecionado(item)}
                  style={{ cursor: 'pointer', transition: 'transform 0.2s' }}
                  onMouseEnter={(e) => e.currentTarget.style.transform = 'scale(1.02)'}
                  onMouseLeave={(e) => e.currentTarget.style.transform = 'scale(1)'}
                >
                  <CartaoItem item={item} />
                </div>
                
                {ehProprioPerfil && (
                  <div style={{ position: 'absolute', top: '10px', right: '10px', display: 'flex', gap: '6px', zIndex: 10 }}>
                    <button
                      onClick={(e) => {
                        e.stopPropagation(); 
                        onEditarItem(item.id);
                      }}
                      style={{
                        backgroundColor: '#fbbf24', color: '#944c0c', border: 'none',
                        padding: '8px 12px', borderRadius: '8px', fontWeight: 'bold', 
                        cursor: 'pointer', boxShadow: '0 2px 4px rgba(0,0,0,0.2)',
                      }}
                    >
                      ✏️ Editar
                    </button>
                    {item.status === 'DISPONIVEL' && (
                      <button
                        title="Excluir item"
                        onClick={(e) => {
                          e.stopPropagation();
                          handleExcluirItem(item);
                        }}
                        style={{
                          backgroundColor: '#dc2626', color: 'white', border: 'none',
                          padding: '8px 10px', borderRadius: '8px', fontWeight: 'bold',
                          cursor: 'pointer', boxShadow: '0 2px 4px rgba(0,0,0,0.2)',
                        }}
                      >
                        🗑️
                      </button>
                    )}
                  </div>
                )}
              </div>
            ))}
          </div>
        )}
      </div>

      <div style={{ backgroundColor: 'white', padding: '30px', borderRadius: '12px', boxShadow: '0 4px 6px rgba(0,0,0,0.1)' }}>
        <h3 style={{ marginTop: 0, color: '#1f2937', marginBottom: '20px' }}>Itens de Interesse ({interesses.length})</h3>
        
        {interesses.length === 0 ? (
          <p style={{ color: '#6b7280' }}>Este usuário ainda não adicionou nenhum item aos interesses.</p>
        ) : (
          <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fill, minmax(220px, 1fr))', gap: '20px' }}>
            {interesses.map((item) => (
              <div 
                key={item.id} 
                onClick={() => setItemSelecionado(item)}
                style={{ cursor: 'pointer', transition: 'transform 0.2s' }}
                onMouseEnter={(e) => e.currentTarget.style.transform = 'scale(1.02)'}
                onMouseLeave={(e) => e.currentTarget.style.transform = 'scale(1)'}
              >
                <CartaoItem item={item} />
              </div>
            ))}
          </div>
        )}
      </div>

      {itemSelecionado && (
        <ModalItem 
          item={itemSelecionado} 
          usuarioLogado={usuarioLogado} 
          onClose={() => setItemSelecionado(null)} 
          onVerPerfil={onVerPerfil} 
          onAbrirChat={onAbrirChat}
          onAtualizar={() => { carregarDadosPerfil(); onAtualizar?.(); }}
        />
      )}

    </div>
  );
}

const inputStyle = {
  width: '100%', padding: '10px', border: '1px solid #ccc', borderRadius: '6px', boxSizing: 'border-box', fontSize: '15px'
};