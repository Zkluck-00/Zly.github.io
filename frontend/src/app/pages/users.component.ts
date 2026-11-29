import { Component, inject } from '@angular/core';
import { DatePipe } from '@angular/common';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { ApiService } from '../core/api.service';
import { UserView } from '../core/models';

@Component({standalone:true,imports:[DatePipe,ReactiveFormsModule],template:`
  <div class="page-heading"><div><span class="eyebrow">EQUIPO</span><h1>Vendedores</h1><p class="muted">Crea las credenciales de acceso para tus trabajadores.</p></div></div>
  @if(error){<div class="error-banner">{{error}}</div>}@if(ok){<div class="success-banner">{{ok}}</div>}
  <div class="team-layout"><section class="panel team-create"><div class="panel-heading"><div><h2>Crear vendedor</h2><p class="muted">El acceso se asigna con rol de vendedor.</p></div></div>
    <form [formGroup]="form" (ngSubmit)="create()"><label>Nombre completo<input formControlName="name" placeholder="Nombre del trabajador"></label><label>Correo electrónico<input type="email" formControlName="email" placeholder="vendedor@ferreteria.com"></label><label>Contraseña temporal<input type="password" formControlName="password" placeholder="Mínimo 10 caracteres"></label><small class="muted">Comparte las credenciales de forma segura con el trabajador.</small><button class="button button-primary full-width" [disabled]="form.invalid||busy">{{busy?'Creando…':'Crear cuenta'}}</button></form>
  </section><section class="panel"><div class="panel-heading"><div><h2>Equipo de trabajo</h2><p class="muted">{{users.length}} cuentas</p></div></div><div class="team-list">@for(u of users;track u.id){<div class="team-row"><div class="avatar">{{u.name[0].toUpperCase()}}</div><div class="team-name"><strong>{{u.name}}</strong><small>{{u.email}}</small></div><span class="badge">Vendedor</span><small class="team-date">Desde {{u.createdAt|date:'dd/MM/yyyy'}}</small></div>}</div>@if(!users.length){<div class="empty-state">Todavía no hay vendedores registrados.</div>}</section></div>`})
export class UsersComponent {
 private api=inject(ApiService);private fb=inject(FormBuilder).nonNullable;users:UserView[]=[];error='';ok='';busy=false;
 form=this.fb.group({name:['',[Validators.required,Validators.maxLength(120)]],email:['',[Validators.required,Validators.email]],password:['',[Validators.required,Validators.minLength(10),Validators.maxLength(72)]]});
 constructor(){this.load();}
 load(){this.api.users().subscribe({next:v=>this.users=v,error:()=>this.error='No se pudo cargar el equipo.'});}
 create(){if(this.form.invalid)return;this.busy=true;this.error='';this.ok='';this.api.createSeller(this.form.getRawValue()).subscribe({next:u=>{this.users=[u,...this.users];this.ok='Cuenta de vendedor creada.';this.form.reset({name:'',email:'',password:''});this.busy=false;},error:e=>{this.error=e?.error?.message||'No se pudo crear la cuenta.';this.busy=false;}});}
}
