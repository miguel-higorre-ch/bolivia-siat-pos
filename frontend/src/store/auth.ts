import { create } from 'zustand';
import { persist } from 'zustand/middleware';
interface User { username:string; nombreCompleto:string; rol:string; }
interface S { token:string|null; user:User|null; isAuth:boolean; login(t:string,u:User):void; logout():void; }
export const useAuthStore = create<S>()(persist(
  (set) => ({ token:null,user:null,isAuth:false,
    login:(token,user)=>set({token,user,isAuth:true}),
    logout:()=>set({token:null,user:null,isAuth:false}) }),
  {name:'lusan-auth'}));
