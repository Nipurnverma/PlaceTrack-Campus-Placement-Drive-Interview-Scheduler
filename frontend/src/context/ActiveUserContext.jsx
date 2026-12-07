import { createContext, useContext, useEffect, useMemo, useState } from 'react';
import toast from 'react-hot-toast';
import api from '../api/client';

const ActiveUserContext = createContext(null);

export function ActiveUserProvider({ children }) {
  const [users, setUsers] = useState([]);
  const [activeUser, setActiveUserState] = useState(null);
  const [loading, setLoading] = useState(true);

  useEffect(() => {
    let mounted = true;
    api.get('/users')
      .then(({ data }) => {
        if (!mounted) return;
        setUsers(data);
        const storedId = Number(localStorage.getItem('placetrackUserId'));
        const selected = data.find((u) => u.id === storedId) || data.find((u) => u.userType === 'STUDENT') || data[0];
        if (selected) {
          setActiveUserState(selected);
          localStorage.setItem('placetrackUserId', String(selected.id));
        }
      })
      .catch(() => toast.error('Could not reach the PlaceTrack API. Start the backend and refresh.'))
      .finally(() => mounted && setLoading(false));
    return () => { mounted = false; };
  }, []);

  const setActiveUser = (userId) => {
    const selected = users.find((u) => u.id === Number(userId));
    if (!selected) return;
    setActiveUserState(selected);
    localStorage.setItem('placetrackUserId', String(selected.id));
    toast.success(`Switched to ${selected.fullName}`);
  };

  const value = useMemo(() => ({ users, activeUser, setActiveUser, loading }), [users, activeUser, loading]);
  return <ActiveUserContext.Provider value={value}>{children}</ActiveUserContext.Provider>;
}

export function useActiveUser() {
  const value = useContext(ActiveUserContext);
  if (!value) throw new Error('useActiveUser must be used inside ActiveUserProvider');
  return value;
}
