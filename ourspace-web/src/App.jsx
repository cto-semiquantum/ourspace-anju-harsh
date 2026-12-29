import React, { useEffect, useState } from 'react';
import { initializeApp } from 'firebase/app';
import { getAuth, onAuthStateChanged, signInWithEmailAndPassword, signOut } from 'firebase/auth';
import { collection, doc, getFirestore, onSnapshot, orderBy, query } from 'firebase/firestore';

const firebaseConfig = {
  apiKey: import.meta.env.VITE_FIREBASE_API_KEY,
  authDomain: import.meta.env.VITE_FIREBASE_AUTH_DOMAIN,
  projectId: import.meta.env.VITE_FIREBASE_PROJECT_ID || 'anju-harsh-ourspace-2026-7efdd',
};

const BROKER_URL =
  import.meta.env.VITE_SUPABASE_BROKER_URL ||
  'https://wxbifoqmyxoeunjxcnwb.supabase.co/functions/v1/storage-broker';

const app = initializeApp(firebaseConfig);
const auth = getAuth(app);
const db = getFirestore(app);

export default function App() {
  const [user, setUser] = useState(null);
  const [email, setEmail] = useState('harsh@love.com');
  const [password, setPassword] = useState('');
  const [error, setError] = useState('');
  const [coupleId, setCoupleId] = useState(null);
  const [loveNote, setLoveNote] = useState('');
  const [photos, setPhotos] = useState([]);
  const [messages, setMessages] = useState([]);
  const [diary, setDiary] = useState([]);
  const [tab, setTab] = useState('photos');
  const [urls, setUrls] = useState({});

  useEffect(() => onAuthStateChanged(auth, setUser), []);

  useEffect(() => {
    if (!user) return;
    return onSnapshot(doc(db, 'users', user.uid), (snap) => {
      setCoupleId(snap.data()?.coupleId || null);
    });
  }, [user]);

  useEffect(() => {
    if (!coupleId) return;
    const unsubCouple = onSnapshot(doc(db, 'couples', coupleId), (snap) => {
      setLoveNote(snap.data()?.loveNote || 'I love you, Anju ❤️');
    });
    const unsubPhotos = onSnapshot(
      query(collection(db, 'couples', coupleId, 'photos'), orderBy('createdAt', 'desc')),
      (snap) => setPhotos(snap.docs.map((d) => ({ id: d.id, ...d.data() })))
    );
    const unsubMsgs = onSnapshot(
      query(collection(db, 'couples', coupleId, 'messages'), orderBy('createdAt', 'desc')),
      (snap) => setMessages(snap.docs.map((d) => ({ id: d.id, ...d.data() })))
    );
    const unsubDiary = onSnapshot(
      query(collection(db, 'couples', coupleId, 'diary'), orderBy('createdAt', 'desc')),
      (snap) => setDiary(snap.docs.map((d) => ({ id: d.id, ...d.data() })))
    );
    return () => {
      unsubCouple();
      unsubPhotos();
      unsubMsgs();
      unsubDiary();
    };
  }, [coupleId]);

  useEffect(() => {
    if (!user || !photos.length) return;
    (async () => {
      const token = await user.getIdToken();
      const next = {};
      for (const p of photos.slice(0, 24)) {
        if (!p.storagePath || urls[p.storagePath]) continue;
        const res = await fetch(BROKER_URL, {
          method: 'POST',
          headers: { 'Content-Type': 'application/json', Authorization: `Bearer ${token}` },
          body: JSON.stringify({ action: 'download-url', storagePath: p.storagePath }),
        });
        const data = await res.json();
        if (data.signedUrl) next[p.storagePath] = data.signedUrl;
      }
      if (Object.keys(next).length) setUrls((prev) => ({ ...prev, ...next }));
    })();
  }, [user, photos]);

  if (!user) {
    return (
      <div style={{ minHeight: '100vh', display: 'grid', placeItems: 'center', padding: 20 }}>
        <form
          onSubmit={async (e) => {
            e.preventDefault();
            setError('');
            try {
              await signInWithEmailAndPassword(auth, email, password);
            } catch (err) {
              setError(err.message);
            }
          }}
          style={{ background: '#101A33', padding: 24, borderRadius: 20, width: '100%', maxWidth: 360 }}
        >
          <h2 style={{ color: '#F48FB1', margin: '0 0 8px' }}>ANJU × HARSH ♡</h2>
          <p style={{ color: '#9AA8C7', fontSize: 13 }}>Web Panel</p>
          <input
            value={email}
            onChange={(e) => setEmail(e.target.value)}
            placeholder="Email"
            style={{ width: '100%', padding: 10, marginBottom: 10, borderRadius: 10, border: '1px solid #26355E', background: '#040814', color: '#fff', boxSizing: 'border-box' }}
          />
          <input
            type="password"
            value={password}
            onChange={(e) => setPassword(e.target.value)}
            placeholder="Password"
            style={{ width: '100%', padding: 10, marginBottom: 12, borderRadius: 10, border: '1px solid #26355E', background: '#040814', color: '#fff', boxSizing: 'border-box' }}
          />
          {error && <p style={{ color: '#ff6b6b', fontSize: 12 }}>{error}</p>}
          <button type="submit" style={{ width: '100%', padding: 12, borderRadius: 12, border: 'none', background: '#F48FB1', color: '#040814', fontWeight: 700, cursor: 'pointer' }}>
            Sign In
          </button>
        </form>
      </div>
    );
  }

  return (
    <div style={{ maxWidth: 900, margin: '0 auto', padding: 20 }}>
      <header style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', marginBottom: 16 }}>
        <div>
          <h2 style={{ color: '#F48FB1', margin: 0 }}>ANJU × HARSH ♡</h2>
          <div style={{ color: '#5B8CFF', fontSize: 13, marginTop: 4 }}>{loveNote}</div>
        </div>
        <button onClick={() => signOut(auth)} style={{ background: '#101A33', color: '#9AA8C7', border: '1px solid #26355E', padding: '8px 14px', borderRadius: 10, cursor: 'pointer' }}>
          Sign Out
        </button>
      </header>

      <div style={{ display: 'flex', gap: 10, marginBottom: 16, flexWrap: 'wrap' }}>
        {['photos', 'chat', 'diary'].map((t) => (
          <button
            key={t}
            onClick={() => setTab(t)}
            style={{
              padding: '8px 16px',
              borderRadius: 999,
              border: 'none',
              background: tab === t ? '#5B8CFF' : '#101A33',
              color: tab === t ? '#040814' : '#F5F7FF',
              fontWeight: 600,
              cursor: 'pointer',
            }}
          >
            {t === 'photos' ? `Photos (${photos.length})` : t === 'chat' ? `Chat (${messages.length})` : `Diary (${diary.length})`}
          </button>
        ))}
      </div>

      {tab === 'photos' && (
        <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fill, minmax(180px, 1fr))', gap: 12 }}>
          {photos.map((p) => (
            <div key={p.id} style={{ background: '#101A33', borderRadius: 16, overflow: 'hidden', border: '1px solid rgba(91,140,255,0.2)' }}>
              {urls[p.storagePath] && (
                <img src={urls[p.storagePath]} alt={p.caption} style={{ width: '100%', height: 180, objectFit: 'cover', display: 'block' }} />
              )}
              <div style={{ padding: 10, fontSize: 12 }}>
                <div style={{ color: '#F5F7FF' }}>{p.caption || 'Memory'}</div>
                <div style={{ color: '#9AA8C7', marginTop: 4 }}>{p.uploaderName} • {p.section}</div>
              </div>
            </div>
          ))}
        </div>
      )}

      {tab === 'chat' && (
        <div style={{ display: 'flex', flexDirection: 'column', gap: 8 }}>
          {messages.map((m) => (
            <div key={m.id} style={{ background: '#101A33', padding: 12, borderRadius: 14 }}>
              <span style={{ color: '#F48FB1', fontSize: 12 }}>{m.senderName}: </span>
              <span>{m.text}</span>
            </div>
          ))}
        </div>
      )}

      {tab === 'diary' && (
        <div style={{ display: 'flex', flexDirection: 'column', gap: 10 }}>
          {diary.map((d) => (
            <div key={d.id} style={{ background: '#101A33', padding: 14, borderRadius: 14 }}>
              <div style={{ color: '#5B8CFF', fontWeight: 700 }}>{d.title}</div>
              <div style={{ color: '#F48FB1', fontSize: 12, marginBottom: 6 }}>{d.authorName}</div>
              <div>{d.body}</div>
            </div>
          ))}
        </div>
      )}
    </div>
  );
}
