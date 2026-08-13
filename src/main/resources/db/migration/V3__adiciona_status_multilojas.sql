ALTER TABLE public.dados_empresas
    ADD COLUMN status_multilojas varchar(20) NOT NULL DEFAULT 'NAO_CONFIGURADO';

ALTER TABLE public.dados_empresas
    ADD CONSTRAINT ck_dados_empresas_status_multilojas
        CHECK (status_multilojas IN ('NAO_CONFIGURADO', 'ATIVO', 'DESATIVADO'));

COMMENT ON COLUMN public.dados_empresas.status_multilojas IS
    'Situacao da integracao Multilojas informada pelo AlraFX.';
