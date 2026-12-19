"use client";

import { useState } from "react";
import { AppShell } from "@/components/layout/AppShell";
import { Alert, Button, EmptyState, Field, Skeleton } from "@/components/ui";
import { useSession } from "@/services/session";
import {
  addTeamMember,
  assignDevPlan,
  createTeam,
  removeTeamMember,
  useTeam,
} from "@/services/api-finance";

export default function TeamPage() {
  const { user } = useSession();
  const team = useTeam();
  const [name, setName] = useState("Minha equipe");
  const [email, setEmail] = useState("");
  const [busy, setBusy] = useState(false);
  const [error, setError] = useState<string | null>(null);
  const [upgraded, setUpgraded] = useState(false);

  const isPlus = user?.planCode === "PREMIUM_PLUS_MONTHLY" || upgraded;
  const currentTeam = team.data;

  async function run(action: () => Promise<unknown>) {
    if (busy) return;
    setBusy(true);
    setError(null);
    try {
      await action();
      team.reload();
    } catch (err) {
      setError((err as Error).message);
    } finally {
      setBusy(false);
    }
  }

  return (
    <AppShell title="Equipe">
      <div className="page-head">
        <div>
          <h2>Operação em equipe</h2>
          <p>
            O plano Premium Plus permite até 10 contas operando no mesmo workspace, com acesso
            compartilhado a categorias, movimentações e indicadores.
          </p>
        </div>
      </div>

      <Alert tone="info" title="Isolamento por workspace">
        Contas da equipe compartilham os dados do workspace. Usuários de outros workspaces não veem
        essas movimentações. Nenhum acesso é decidido pelo frontend.
      </Alert>

      {error && <Alert tone="danger" title="Não foi possível concluir">{error}</Alert>}

      {!isPlus ? (
        <section className="card">
          <h2>Disponível no Premium Plus</h2>
          <p className="muted">
            Seu plano atual não habilita equipe. O limite de 10 contas é definido no catálogo do
            backend.
          </p>
          <Button
            variant="secondary"
            onClick={() => run(async () => {
              await assignDevPlan("PREMIUM_PLUS_MONTHLY");
              setUpgraded(true);
              // recarrega a sessão para refletir o novo plano
              window.location.reload();
            })}
            disabled={busy}
          >
            Ativar Premium Plus (apenas dev)
          </Button>
        </section>
      ) : team.loading && team.data === null ? (
        <div className="card"><Skeleton height="8rem" /></div>
      ) : currentTeam ? (
        <>
          <section className="card">
            <div className="row" style={{ justifyContent: "space-between" }}>
              <h2>{currentTeam.name}</h2>
              <span className="badge badge-info">
                {currentTeam.members.length}/{currentTeam.limit} contas
              </span>
            </div>
            <p className="muted">
              {currentTeam.availableSlots} vaga(s) disponível(is). ID do workspace: {currentTeam.id}
            </p>
          </section>

          <section className="card mt-6">
            <h2>Adicionar conta</h2>
            <form onSubmit={(event) => {
              event.preventDefault();
              if (!email.trim()) return;
              run(async () => { await addTeamMember(email.trim()); setEmail(""); });
            }}>
              <Field label="E-mail do usuário" htmlFor="member-email" hint="A conta deve estar cadastrada.">
                <input
                  className="input"
                  id="member-email"
                  type="email"
                  value={email}
                  onChange={(event) => setEmail(event.target.value)}
                />
              </Field>
              <Button type="submit" disabled={busy || currentTeam.availableSlots === 0}>
                Adicionar
              </Button>
            </form>
          </section>

          <section className="card mt-6">
            <h2>Contas da equipe</h2>
            <div className="list">
              {currentTeam.members.map((member) => (
                <div className="list-item" key={member.id}>
                  <div className="list-item-main">
                    <div className="list-item-title">{member.name}</div>
                    <div className="list-item-sub">{member.email}</div>
                  </div>
                  {member.id === currentTeam.ownerId ? (
                    <span className="badge badge-success">Dono</span>
                  ) : (
                    <Button
                      variant="secondary"
                      className="btn-sm"
                      disabled={busy}
                      onClick={() => run(() => removeTeamMember(member.id))}
                    >
                      Remover
                    </Button>
                  )}
                </div>
              ))}
            </div>
          </section>
        </>
      ) : (
        <EmptyState
          title="Nenhuma equipe criada"
          description="Crie uma equipe para convidar até 10 contas e operar em conjunto."
        />
      )}

      {isPlus && !team.data && !team.loading && (
        <section className="card mt-6">
          <Field label="Nome da equipe" htmlFor="team-name">
            <input className="input" id="team-name" value={name}
              onChange={(event) => setName(event.target.value)} />
          </Field>
          <Button disabled={busy} onClick={() => run(() => createTeam(name))}>Criar equipe</Button>
        </section>
      )}
    </AppShell>
  );
}
