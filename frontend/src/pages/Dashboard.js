import React, { useState, useEffect, useRef } from 'react';
import { useAuth } from '../context/AuthContext';
import { documentAPI, chatAPI } from '../services/api';

const Dashboard = () => {
  const { user, logout } = useAuth();
  const [documents, setDocuments] = useState([]);
  const [selectedDoc, setSelectedDoc] = useState(null);
  const [queryAllDocs, setQueryAllDocs] = useState(false); // NEW: Query all documents mode
  const [messages, setMessages] = useState([]);
  const [question, setQuestion] = useState('');
  const [loading, setLoading] = useState(false);
  const [uploading, setUploading] = useState(false);
  const [error, setError] = useState('');
  
  const messagesEndRef = useRef(null);
  const fileInputRef = useRef(null);

  // Load documents on mount
  useEffect(() => {
    loadDocuments();
  }, []);

  // Load chat history when document is selected
  useEffect(() => {
    if (selectedDoc && !queryAllDocs) {
      loadChatHistory(selectedDoc.documentId);
    } else {
      setMessages([]);
    }
  }, [selectedDoc, queryAllDocs]);

  // Scroll to bottom of messages
  useEffect(() => {
    messagesEndRef.current?.scrollIntoView({ behavior: 'smooth' });
  }, [messages]);

  const loadDocuments = async () => {
    try {
      const response = await documentAPI.getAll();
      setDocuments(response.data);
    } catch (err) {
      console.error('Failed to load documents:', err);
    }
  };

  const loadChatHistory = async (documentId) => {
    try {
      const response = await chatAPI.getHistory(documentId);
      const history = response.data.map(chat => ([
        { type: 'user', content: chat.question },
        { type: 'assistant', content: chat.answer, confidence: chat.confidence }
      ])).flat();
      setMessages(history);
    } catch (err) {
      console.error('Failed to load chat history:', err);
    }
  };

  const handleUpload = async (e) => {
    const file = e.target.files[0];
    if (!file) return;

    if (!file.name.endsWith('.pdf')) {
      setError('Please upload a PDF file');
      return;
    }

    setUploading(true);
    setError('');

    try {
      const response = await documentAPI.upload(file);
      setDocuments([response.data, ...documents]);
      setSelectedDoc(response.data);
    } catch (err) {
      setError(err.response?.data?.error || 'Failed to upload document');
    } finally {
      setUploading(false);
      fileInputRef.current.value = '';
    }
  };

  const handleDeleteDocument = async (docId) => {
    if (!window.confirm('Delete this document?')) return;

    try {
      await documentAPI.delete(docId);
      setDocuments(documents.filter(d => d.id !== docId));
      if (selectedDoc?.id === docId) {
        setSelectedDoc(null);
      }
    } catch (err) {
      setError('Failed to delete document');
    }
  };

  const handleAsk = async (e) => {
    e.preventDefault();
    if (!question.trim()) return;
    
    // Need either a selected doc OR query all docs mode
    if (!selectedDoc && !queryAllDocs) return;

    const userMessage = { type: 'user', content: question };
    setMessages([...messages, userMessage]);
    setQuestion('');
    setLoading(true);

    try {
      // Determine which document(s) to query
      const docId = queryAllDocs ? 'all' : selectedDoc.documentId;
      const response = await chatAPI.ask(docId, question);
      const assistantMessage = {
        type: 'assistant',
        content: response.data.answer,
        confidence: response.data.confidence,
        sources: response.data.sources
      };
      setMessages(prev => [...prev, assistantMessage]);
    } catch (err) {
      setMessages(prev => [...prev, {
        type: 'assistant',
        content: 'Sorry, I encountered an error. Please try again.',
        error: true
      }]);
    } finally {
      setLoading(false);
    }
  };

  // Toggle "Query All Documents" mode
  const handleToggleAllDocs = () => {
    setQueryAllDocs(!queryAllDocs);
    if (!queryAllDocs) {
      // Entering "all docs" mode
      setSelectedDoc(null);
      setMessages([]);
    }
  };

  return (
    <div className="min-h-screen bg-gray-900 flex">
      {/* Sidebar */}
      <div className="w-72 bg-gray-800 border-r border-gray-700 flex flex-col">
        {/* Header */}
        <div className="p-4 border-b border-gray-700">
          <h1 className="text-xl font-bold text-white flex items-center gap-2">
            🔍 DocuQuery
          </h1>
          <p className="text-sm text-gray-400 mt-1">Hi, {user?.name}</p>
        </div>

        {/* Upload Button */}
        <div className="p-4">
          <input
            type="file"
            ref={fileInputRef}
            onChange={handleUpload}
            accept=".pdf"
            className="hidden"
          />
          <button
            onClick={() => fileInputRef.current?.click()}
            disabled={uploading}
            className="w-full py-2 px-4 bg-blue-600 hover:bg-blue-700 text-white rounded-lg flex items-center justify-center gap-2 transition disabled:opacity-50"
          >
            {uploading ? (
              <>
                <svg className="animate-spin h-5 w-5" viewBox="0 0 24 24">
                  <circle className="opacity-25" cx="12" cy="12" r="10" stroke="currentColor" strokeWidth="4" fill="none"></circle>
                  <path className="opacity-75" fill="currentColor" d="M4 12a8 8 0 018-8V0C5.373 0 0 5.373 0 12h4z"></path>
                </svg>
                Uploading...
              </>
            ) : (
              <>
                <svg className="w-5 h-5" fill="none" stroke="currentColor" viewBox="0 0 24 24">
                  <path strokeLinecap="round" strokeLinejoin="round" strokeWidth={2} d="M12 4v16m8-8H4" />
                </svg>
                Upload PDF
              </>
            )}
          </button>
        </div>

        {/* Document List */}
        <div className="flex-1 overflow-y-auto px-2">
          <p className="px-2 py-1 text-xs text-gray-500 uppercase tracking-wider">Documents</p>
          
          {/* Query All Documents Option */}
          {documents.length >= 2 && (
            <div
              onClick={handleToggleAllDocs}
              className={`group flex items-center gap-2 px-3 py-2 rounded-lg cursor-pointer mb-2 transition ${
                queryAllDocs
                  ? 'bg-purple-600/20 text-purple-400 border border-purple-500/50'
                  : 'hover:bg-gray-700 text-gray-300 border border-transparent'
              }`}
            >
              <svg className="w-4 h-4 flex-shrink-0" fill="none" stroke="currentColor" viewBox="0 0 24 24">
                <path strokeLinecap="round" strokeLinejoin="round" strokeWidth={2} d="M19 11H5m14 0a2 2 0 012 2v6a2 2 0 01-2 2H5a2 2 0 01-2-2v-6a2 2 0 012-2m14 0V9a2 2 0 00-2-2M5 11V9a2 2 0 012-2m0 0V5a2 2 0 012-2h6a2 2 0 012 2v2M7 7h10" />
              </svg>
              <span className="truncate flex-1 text-sm font-medium">🔗 Compare All Docs</span>
              {queryAllDocs && (
                <span className="text-xs bg-purple-600 px-2 py-0.5 rounded">ON</span>
              )}
            </div>
          )}
          
          {documents.length === 0 ? (
            <p className="px-4 py-8 text-center text-gray-500 text-sm">
              No documents yet.<br />Upload a PDF to get started.
            </p>
          ) : (
            documents.map(doc => (
              <div
                key={doc.id}
                onClick={() => {
                  setSelectedDoc(doc);
                  setQueryAllDocs(false); // Turn off "all docs" mode
                }}
                className={`group flex items-center gap-2 px-3 py-2 rounded-lg cursor-pointer mb-1 transition ${
                  selectedDoc?.id === doc.id && !queryAllDocs
                    ? 'bg-blue-600/20 text-blue-400'
                    : 'hover:bg-gray-700 text-gray-300'
                }`}
              >
                <svg className="w-4 h-4 flex-shrink-0" fill="none" stroke="currentColor" viewBox="0 0 24 24">
                  <path strokeLinecap="round" strokeLinejoin="round" strokeWidth={2} d="M9 12h6m-6 4h6m2 5H7a2 2 0 01-2-2V5a2 2 0 012-2h5.586a1 1 0 01.707.293l5.414 5.414a1 1 0 01.293.707V19a2 2 0 01-2 2z" />
                </svg>
                <span className="truncate flex-1 text-sm">{doc.filename}</span>
                <button
                  onClick={(e) => {
                    e.stopPropagation();
                    handleDeleteDocument(doc.id);
                  }}
                  className="opacity-0 group-hover:opacity-100 p-1 hover:text-red-400 transition"
                >
                  <svg className="w-4 h-4" fill="none" stroke="currentColor" viewBox="0 0 24 24">
                    <path strokeLinecap="round" strokeLinejoin="round" strokeWidth={2} d="M19 7l-.867 12.142A2 2 0 0116.138 21H7.862a2 2 0 01-1.995-1.858L5 7m5 4v6m4-6v6m1-10V4a1 1 0 00-1-1h-4a1 1 0 00-1 1v3M4 7h16" />
                  </svg>
                </button>
              </div>
            ))
          )}
        </div>

        {/* Logout */}
        <div className="p-4 border-t border-gray-700">
          <button
            onClick={logout}
            className="w-full py-2 px-4 text-gray-400 hover:text-white hover:bg-gray-700 rounded-lg transition flex items-center justify-center gap-2"
          >
            <svg className="w-5 h-5" fill="none" stroke="currentColor" viewBox="0 0 24 24">
              <path strokeLinecap="round" strokeLinejoin="round" strokeWidth={2} d="M17 16l4-4m0 0l-4-4m4 4H7m6 4v1a3 3 0 01-3 3H6a3 3 0 01-3-3V7a3 3 0 013-3h4a3 3 0 013 3v1" />
            </svg>
            Logout
          </button>
        </div>
      </div>

      {/* Main Chat Area */}
      <div className="flex-1 flex flex-col">
        {/* Error Banner */}
        {error && (
          <div className="bg-red-500/10 border-b border-red-500/50 text-red-400 p-3 text-sm">
            {error}
            <button onClick={() => setError('')} className="ml-2 underline">Dismiss</button>
          </div>
        )}

        {selectedDoc || queryAllDocs ? (
          <>
            {/* Chat Header */}
            <div className="bg-gray-800 border-b border-gray-700 p-4">
              {queryAllDocs ? (
                <>
                  <h2 className="text-white font-medium flex items-center gap-2">
                    <span className="text-purple-400">🔗</span> Query All Documents
                  </h2>
                  <p className="text-sm text-gray-400">
                    Ask questions across {documents.length} documents • Compare, analyze, and discover insights
                  </p>
                </>
              ) : (
                <>
                  <h2 className="text-white font-medium">{selectedDoc.filename}</h2>
                  <p className="text-sm text-gray-400">
                    {selectedDoc.chunksCount} chunks • Uploaded {new Date(selectedDoc.uploadDate).toLocaleDateString()}
                  </p>
                </>
              )}
            </div>

            {/* Messages */}
            <div className="flex-1 overflow-y-auto p-4 space-y-4">
              {messages.length === 0 ? (
                <div className="text-center py-12">
                  <div className="text-6xl mb-4">{queryAllDocs ? '🔗' : '💬'}</div>
                  <h3 className="text-xl text-white mb-2">
                    {queryAllDocs ? 'Compare Your Documents' : 'Start asking questions'}
                  </h3>
                  <p className="text-gray-400">
                    {queryAllDocs 
                      ? 'Ask questions that span across all your uploaded documents. Example: "Compare my resume to the job requirements"' 
                      : `Ask anything about "${selectedDoc?.filename}"`
                    }
                  </p>
                  {queryAllDocs && (
                    <div className="mt-4 p-3 bg-purple-900/30 rounded-lg inline-block text-left">
                      <p className="text-sm text-purple-300 font-medium mb-2">💡 Try asking:</p>
                      <ul className="text-sm text-gray-400 space-y-1">
                        <li>• "Am I a good fit for this job?"</li>
                        <li>• "What skills do I need to improve?"</li>
                        <li>• "Summarize the key points from all docs"</li>
                      </ul>
                    </div>
                  )}
                </div>
              ) : (
                messages.map((msg, idx) => (
                  <div
                    key={idx}
                    className={`flex ${msg.type === 'user' ? 'justify-end' : 'justify-start'}`}
                  >
                    <div
                      className={`max-w-[70%] rounded-2xl px-4 py-3 ${
                        msg.type === 'user'
                          ? 'bg-blue-600 text-white'
                          : msg.error
                          ? 'bg-red-500/20 text-red-300'
                          : 'bg-gray-700 text-gray-100'
                      }`}
                    >
                      <p className="whitespace-pre-wrap">{msg.content}</p>
                      {msg.confidence && (
                        <p className="text-xs mt-2 opacity-70">
                          Confidence: {(msg.confidence * 100).toFixed(1)}%
                        </p>
                      )}
                    </div>
                  </div>
                ))
              )}
              {loading && (
                <div className="flex justify-start">
                  <div className="bg-gray-700 rounded-2xl px-4 py-3">
                    <div className="flex space-x-2">
                      <div className="w-2 h-2 bg-gray-400 rounded-full animate-bounce"></div>
                      <div className="w-2 h-2 bg-gray-400 rounded-full animate-bounce" style={{ animationDelay: '0.1s' }}></div>
                      <div className="w-2 h-2 bg-gray-400 rounded-full animate-bounce" style={{ animationDelay: '0.2s' }}></div>
                    </div>
                  </div>
                </div>
              )}
              <div ref={messagesEndRef} />
            </div>

            {/* Input */}
            <form onSubmit={handleAsk} className="p-4 bg-gray-800 border-t border-gray-700">
              <div className="flex gap-3">
                <input
                  type="text"
                  value={question}
                  onChange={(e) => setQuestion(e.target.value)}
                  placeholder={queryAllDocs 
                    ? "Ask a question across all your documents..." 
                    : "Ask a question about the document..."
                  }
                  className="flex-1 px-4 py-3 bg-gray-700 border border-gray-600 rounded-xl text-white placeholder-gray-400 focus:outline-none focus:border-blue-500 transition"
                  disabled={loading}
                />
                <button
                  type="submit"
                  disabled={loading || !question.trim()}
                  className="px-6 py-3 bg-blue-600 hover:bg-blue-700 text-white rounded-xl transition disabled:opacity-50 disabled:cursor-not-allowed"
                >
                  <svg className="w-5 h-5" fill="none" stroke="currentColor" viewBox="0 0 24 24">
                    <path strokeLinecap="round" strokeLinejoin="round" strokeWidth={2} d="M12 19l9 2-9-18-9 18 9-2zm0 0v-8" />
                  </svg>
                </button>
              </div>
            </form>
          </>
        ) : (
          /* No Document Selected */
          <div className="flex-1 flex items-center justify-center">
            <div className="text-center">
              <div className="text-8xl mb-6">📄</div>
              <h2 className="text-2xl text-white mb-2">Select a Document</h2>
              <p className="text-gray-400 mb-6">Choose a document from the sidebar or upload a new PDF</p>
              <button
                onClick={() => fileInputRef.current?.click()}
                className="px-6 py-3 bg-blue-600 hover:bg-blue-700 text-white rounded-lg transition"
              >
                Upload Your First PDF
              </button>
            </div>
          </div>
        )}
      </div>
    </div>
  );
};

export default Dashboard;
