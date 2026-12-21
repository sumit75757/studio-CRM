import { create } from 'zustand';
import {
  GoogleAuthProvider,
  onAuthStateChanged,
  signInWithEmailAndPassword,
  signInWithPopup,
  signOut,
} from 'firebase/auth';
import {
  collection,
  addDoc,
  updateDoc,
  deleteDoc,
  doc,
  onSnapshot,
  query,
  orderBy,
  serverTimestamp,
} from 'firebase/firestore';
import { auth, db, isFirebaseConfigured } from '../firebase.js';
import { calculateOrderTotals } from '../utils/calculations.js';

let unsubInquiries = null;
let unsubOrders = null;
let unsubAccessories = null;

function stopListeners() {
  if (unsubInquiries) {
    unsubInquiries();
    unsubInquiries = null;
  }
  if (unsubOrders) {
    unsubOrders();
    unsubOrders = null;
  }
  if (unsubAccessories) {
    unsubAccessories();
    unsubAccessories = null;
  }
}

export const useCrmStore = create((set, get) => ({
  user: null,
  authLoading: isFirebaseConfigured,
  authError: null,
  dataLoading: false,
  dataError: null,

  inquiries: [],
  orders: [],
  accessories: [],

  initAuth: () => {
    if (!isFirebaseConfigured || !auth) {
      set({ authLoading: false, user: null });
      return () => {};
    }

    const unsubscribe = onAuthStateChanged(auth, (user) => {
      set({ user, authLoading: false, authError: null });
      if (user) {
        get().startListeners();
      } else {
        stopListeners();
        set({ inquiries: [], orders: [], accessories: [] });
      }
    });

    return () => {
      unsubscribe();
      stopListeners();
    };
  },

  login: async (email, password) => {
    if (!auth) {
      set({ authError: 'Firebase is not configured. Add your .env credentials.' });
      return false;
    }
    set({ authError: null });
    try {
      await signInWithEmailAndPassword(auth, email.trim(), password);
      return true;
    } catch (err) {
      const message =
        err.code === 'auth/invalid-credential' || err.code === 'auth/wrong-password'
          ? 'Invalid email or password.'
          : err.message || 'Sign-in failed.';
      set({ authError: message });
      return false;
    }
  },

  loginWithGoogle: async () => {
    if (!auth) {
      set({ authError: 'Firebase is not configured. Add your .env credentials.' });
      return false;
    }
    set({ authError: null });
    try {
      const provider = new GoogleAuthProvider();
      await signInWithPopup(auth, provider);
      return true;
    } catch (err) {
      const message =
        err.code === 'auth/popup-closed-by-user' || err.code === 'auth/cancelled-popup-request'
          ? 'Google sign-in was cancelled.'
          : err.code === 'auth/popup-blocked'
            ? 'Popup was blocked by your browser. Please allow popups and try again.'
            : err.message || 'Google sign-in failed.';
      set({ authError: message });
      return false;
    }
  },

  logout: async () => {
    if (!auth) return;
    stopListeners();
    await signOut(auth);
  },

  startListeners: () => {
    if (!db) return;
    stopListeners();
    set({ dataLoading: true, dataError: null });

    const handleErr = (err) => {
      console.error('Firestore listener error:', err);
      set({ dataError: err.message || 'Failed to sync data.', dataLoading: false });
    };

    unsubInquiries = onSnapshot(
      query(collection(db, 'inquiries'), orderBy('createdAt', 'desc')),
      (snap) => {
        const items = snap.docs.map((d) => ({ id: d.id, ...d.data() }));
        set({ inquiries: items, dataLoading: false });
      },
      handleErr
    );

    unsubOrders = onSnapshot(
      query(collection(db, 'orders'), orderBy('createdAt', 'desc')),
      (snap) => {
        const items = snap.docs.map((d) => ({ id: d.id, ...d.data() }));
        set({ orders: items, dataLoading: false });
      },
      handleErr
    );

    unsubAccessories = onSnapshot(
      query(collection(db, 'accessories'), orderBy('createdAt', 'desc')),
      (snap) => {
        const items = snap.docs.map((d) => ({ id: d.id, ...d.data() }));
        set({ accessories: items, dataLoading: false });
      },
      handleErr
    );
  },

  // --- Inquiries CRUD ---
  addInquiry: async (payload) => {
    if (!db) throw new Error('Firestore not initialized');
    const docRef = await addDoc(collection(db, 'inquiries'), {
      clientName: payload.clientName.trim(),
      phone: payload.phone.trim(),
      eventType: payload.eventType,
      eventDate: payload.eventDate || '',
      description: payload.description?.trim() || '',
      requirement: payload.requirement?.trim() || '',
      estimatedBudget: payload.estimatedBudget ? Number(payload.estimatedBudget) : null,
      source: payload.source?.trim() || '',
      status: payload.status || 'open',
      closedReason:
        payload.status === 'closed-lost' ? payload.closedReason?.trim() || '' : '',
      linkedOrderId: payload.linkedOrderId || '',
      createdAt: serverTimestamp(),
      updatedAt: serverTimestamp(),
    });
    return docRef.id;
  },

  updateInquiry: async (id, payload) => {
    if (!db) throw new Error('Firestore not initialized');
    const data = {
      ...payload,
      updatedAt: serverTimestamp(),
    };
    if (data.estimatedBudget !== undefined) {
      data.estimatedBudget = data.estimatedBudget ? Number(data.estimatedBudget) : null;
    }
    if (data.status && data.status !== 'closed-lost') {
      data.closedReason = '';
    }
    await updateDoc(doc(db, 'inquiries', id), data);
  },

  deleteInquiry: async (id) => {
    if (!db) throw new Error('Firestore not initialized');
    await deleteDoc(doc(db, 'inquiries', id));
  },

  // --- Orders CRUD ---
  addOrder: async (payload) => {
    if (!db) throw new Error('Firestore not initialized');
    const normalizedExpenses = (payload.expenses || []).map((e) => ({
      category: e.category || 'Other',
      label: (e.label || '').trim(),
      amount: Number(e.amount) || 0,
      paidTo: (e.paidTo || '').trim(),
      paidBy: (e.paidBy || 'Studio Owner').trim(),
      paymentStatus: e.paymentStatus || 'pending',
      notes: (e.notes || '').trim(),
    }));

    const totals = calculateOrderTotals(
      payload.totalOrderAmount,
      payload.amountReceived,
      normalizedExpenses
    );

    const docRef = await addDoc(collection(db, 'orders'), {
      linkedInquiryId: payload.linkedInquiryId || '',
      clientName: payload.clientName.trim(),
      eventType: payload.eventType,
      eventDate: payload.eventDate || '',
      orderStatus: payload.orderStatus || 'pending',
      ...totals,
      expenses: normalizedExpenses,
      notes: payload.notes?.trim() || '',
      createdAt: serverTimestamp(),
      updatedAt: serverTimestamp(),
    });

    if (payload.linkedInquiryId) {
      await updateDoc(doc(db, 'inquiries', payload.linkedInquiryId), {
        linkedOrderId: docRef.id,
        status: 'closed-won',
        updatedAt: serverTimestamp(),
      });
    }

    return docRef.id;
  },

  updateOrder: async (id, payload) => {
    if (!db) throw new Error('Firestore not initialized');
    const normalizedExpenses = (payload.expenses || []).map((e) => ({
      category: e.category || 'Other',
      label: (e.label || '').trim(),
      amount: Number(e.amount) || 0,
      paidTo: (e.paidTo || '').trim(),
      paidBy: (e.paidBy || 'Studio Owner').trim(),
      paymentStatus: e.paymentStatus || 'pending',
      notes: (e.notes || '').trim(),
    }));

    const totals = calculateOrderTotals(
      payload.totalOrderAmount,
      payload.amountReceived,
      normalizedExpenses
    );

    await updateDoc(doc(db, 'orders', id), {
      linkedInquiryId: payload.linkedInquiryId || '',
      clientName: payload.clientName.trim(),
      eventType: payload.eventType,
      eventDate: payload.eventDate || '',
      orderStatus: payload.orderStatus || 'pending',
      ...totals,
      expenses: normalizedExpenses,
      notes: payload.notes?.trim() || '',
      updatedAt: serverTimestamp(),
    });
  },

  deleteOrder: async (id) => {
    if (!db) throw new Error('Firestore not initialized');
    await deleteDoc(doc(db, 'orders', id));
  },

  // --- Accessories CRUD ---
  addAccessory: async (payload) => {
    if (!db) throw new Error('Firestore not initialized');
    const docRef = await addDoc(collection(db, 'accessories'), {
      item: payload.item.trim(),
      category: payload.category,
      amount: Number(payload.amount) || 0,
      vendor: payload.vendor?.trim() || '',
      purchaseDate: payload.purchaseDate || '',
      notes: payload.notes?.trim() || '',
      createdAt: serverTimestamp(),
    });
    return docRef.id;
  },

  updateAccessory: async (id, payload) => {
    if (!db) throw new Error('Firestore not initialized');
    await updateDoc(doc(db, 'accessories', id), {
      item: payload.item.trim(),
      category: payload.category,
      amount: Number(payload.amount) || 0,
      vendor: payload.vendor?.trim() || '',
      purchaseDate: payload.purchaseDate || '',
      notes: payload.notes?.trim() || '',
    });
  },

  deleteAccessory: async (id) => {
    if (!db) throw new Error('Firestore not initialized');
    await deleteDoc(doc(db, 'accessories', id));
  },
}));
