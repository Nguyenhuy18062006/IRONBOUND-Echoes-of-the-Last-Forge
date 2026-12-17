import React, { useEffect, useState } from 'react';
import { createRoot } from 'react-dom/client';
import './game.css';

async function requestRuns(options) {
  const response = await fetch('/api/runs', options);
  if (!response.ok) throw new Error('HTTP ' + response.status);
  return response.json();
}

function App() {
  const [scores, setScores] = useState([]);
  const [board, setBoard] = useState('Đang tải kết quả…');
  const [saveStatus, setSaveStatus] = useState('');
  const [retry, setRetry] = useState(null);
  const [gameError, setGameError] = useState(false);

  async function loadScores() {
    try {
      const runs = await requestRuns();
      setScores(runs);
      setBoard(runs.length ? '' : 'Chưa có lượt chơi.');
    } catch {
      setBoard('Không tải được kết quả.');
    }
  }

  async function save(result) {
    setRetry(null);
    setSaveStatus('Đang lưu lượt chơi…');
    try {
      await requestRuns({
        method: 'POST',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify(result),
      });
      setSaveStatus('Đã lưu lượt chơi.');
      await loadScores();
    } catch {
      setSaveStatus('Chưa lưu được lượt chơi.');
      setRetry(result);
    }
  }

  useEffect(() => {
    loadScores();
    const onFinish = ({ detail }) => save({ id: crypto.randomUUID(), ...detail });
    window.addEventListener('gearsmith:run-finished', onFinish);

    const script = document.createElement('script');
    script.src = './game/game.nocache.js';
    script.onerror = () => setGameError(true);
    document.body.appendChild(script);

    return () => {
      window.removeEventListener('gearsmith:run-finished', onFinish);
      script.remove();
    };
  }, []);

  return (
    <main>
      <header><h1>IRONBOUND</h1><p>Developer Mode</p></header>
      <div id="game" data-developer-mode="true" data-report-runs="true" aria-label="Môi trường kiểm thử IRONBOUND">
        {gameError && <p role="alert">Không tải được game. Hãy tải lại trang.</p>}
      </div>
      <footer aria-label="Điều khiển">
        <span><kbd>W</kbd> <kbd>A</kbd> <kbd>S</kbd> <kbd>D</kbd> Di chuyển</span>
        <span><kbd>Chuột trái</kbd> / <kbd>F</kbd> Vung búa</span>
        <span><kbd>Space</kbd> Lăn né</span>
        <span><kbd>F2</kbd> Phòng thử chiến đấu</span>
      </footer>
      <section aria-labelledby="results">
        <h2 id="results">Kết quả phòng thử nghiệm</h2>
        <p role="status">{saveStatus}</p>
        {retry && <button onClick={() => save(retry)}>Thử lưu lại</button>}
        {board && <p>{board}</p>}
        {scores.length > 0 && (
          <table>
            <thead><tr><th scope="col">Hạng</th><th scope="col">Kết quả</th><th scope="col">Đợt</th><th scope="col">Vàng</th><th scope="col">Thời gian</th></tr></thead>
            <tbody>{scores.map((run, i) => (
              <tr key={run.id}>
                <td>{i + 1}</td><td>{run.won ? 'Thắng' : 'Thua'}</td><td>{run.wave}/3</td>
                <td>{run.gold}</td><td>{(run.durationMs / 1000).toFixed(1)} giây</td>
              </tr>
            ))}</tbody>
          </table>
        )}
      </section>
    </main>
  );
}

createRoot(document.getElementById('root')).render(<App />);
