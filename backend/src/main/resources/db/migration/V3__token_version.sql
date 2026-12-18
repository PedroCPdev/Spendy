-- Versão dos tokens do usuário: o JWT carrega a versão, e "Sair" incrementa para invalidar os tokens já emitidos.
alter table users add column token_version integer not null default 0;
