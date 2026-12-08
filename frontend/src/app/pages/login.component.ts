import { Component, inject } from '@angular/core';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { Router } from '@angular/router';
import { AuthService } from '../core/auth.service';

@Component({standalone:true, imports:[ReactiveFormsModule], template:`
  <main class="login-page">
    <section class="login-panel">
      <a class="brand login-brand" href="/login"><span class="brand-mark">Z</span><span>Zly<small>FERRETERÍA</small></span></a>
      <div class="login-copy"><span class="eyebrow">PANEL DE GESTIÓN</span><h1>Todo listo para<br>poner manos a la obra.</h1><p>Inicia sesión para gestionar tus productos, ventas e inventario.</p></div>
      <div class="login-foot">© 2026 Zly · Herramientas para tu negocio</div>
    </section>
    <section class="login-form-wrap"><form class="login-card" [formGroup]="form" (ngSubmit)="submit()">
      <div class="form-kicker">BIENVENIDO DE NUEVO</div><h2>Iniciar sesión</h2><p class="muted">Ingresa tus credenciales para continuar.</p>
      <label>Correo electrónico<input type="email" formControlName="email" placeholder="nombre@ferreteria.com" autocomplete="username"></label>
      @if (form.controls.email.touched && form.controls.email.invalid) { <small class="field-error">Escribe un correo válido.</small> }
      <label>Contraseña<input type="password" formControlName="password" placeholder="Tu contraseña" autocomplete="current-password"></label>
      @if (error || auth.sessionNotice()) { <div class="error-banner">{{ error || auth.sessionNotice() }}</div> }
      <button class="button button-primary login-button" [disabled]="form.invalid || busy">{{ busy ? 'Ingresando…' : 'Ingresar al sistema' }} <span>→</span></button>
      <div class="login-hint">¿Necesitas acceso? Solicita tus credenciales al administrador.</div>
    </form></section>
  </main>`})
export class LoginComponent {
  private fb=inject(FormBuilder).nonNullable; auth=inject(AuthService); private router=inject(Router);
  form=this.fb.group({email:['',[Validators.required,Validators.email]],password:['',Validators.required]}); error=''; busy=false;
  async submit(){ if(this.form.invalid)return; this.busy=true;this.error='';try{const v=this.form.getRawValue();await this.auth.login(v.email,v.password);await this.router.navigateByUrl('/app');}catch(e:any){this.error=e?.error?.message||'No se pudo iniciar sesión. Revisa tus datos.';}finally{this.busy=false;} }
}
