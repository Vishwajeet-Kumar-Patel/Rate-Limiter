import { useMemo, useState } from "react";
import { useMutation, useQuery, useQueryClient } from "@tanstack/react-query";
import { Link, Navigate, Route, Routes, useLocation, useNavigate } from "react-router-dom";
import {
  Activity, Boxes, ChevronDown, CircleHelp, Gauge, KeyRound, LogOut,
  Plus, Radio, Shield, SlidersHorizontal, X,
} from "lucide-react";
import { api, ApiCredential, clearApiCredentials, CreatedApiCredential, ManagedApplication, ManagedEnvironment, Policy, PolicyAssignment, setApiCredentials } from "./api";
import "./management-workflows.css";

function App() {
  const [authenticated, setAuthenticated] = useState(false);
  const [email, setEmail] = useState("");
  const [password, setPassword] = useState("");
  const [loginError, setLoginError] = useState("");
  const [registerMode, setRegisterMode] = useState(false);
  const [showPolicyForm, setShowPolicyForm] = useState(false);
  const [showAppForm, setShowAppForm] = useState(false);
  const [selectedApp, setSelectedApp] = useState<ManagedApplication | null>(null);
  const [selectedCredentialApp, setSelectedCredentialApp] = useState<ManagedApplication | null>(null);
  const [toast, setToast] = useState("");
  const queryClient = useQueryClient();
  const location = useLocation();
  const navigate = useNavigate();

  const policiesQuery = useQuery({
    queryKey: ["policies"],
    queryFn: async () => (await api.get<Policy[]>("/policies")).data,
    enabled: authenticated,
  });
  const applicationsQuery = useQuery({
    queryKey: ["applications"],
    queryFn: async () => (await api.get<ManagedApplication[]>("/applications")).data,
    enabled: authenticated,
  });

  const activePolicies = useMemo(
    () => policiesQuery.data?.filter((policy) => policy.status === "ACTIVE").length ?? 0,
    [policiesQuery.data],
  );

  function signIn(event: React.FormEvent) {
    event.preventDefault();
    setApiCredentials(email, password);
    api.get("/policies")
      .then(() => {
        setLoginError("");
        setAuthenticated(true);
      })
      .catch(() => {
        clearApiCredentials();
        setLoginError("Could not sign in. Check your account and API availability.");
      });
  }

  function register(event: React.FormEvent) {
    event.preventDefault();
    api.post("/auth/register", { email, password })
      .then(() => {
        setApiCredentials(email, password);
        return api.get("/policies");
      })
      .then(() => {
        setLoginError("");
        setAuthenticated(true);
      })
      .catch(() => {
        clearApiCredentials();
        setLoginError("Registration failed. Use a valid email and a password of at least 12 characters.");
      });
  }

  function signOut() {
    clearApiCredentials();
    setAuthenticated(false);
    setPassword("");
    queryClient.clear();
    navigate("/");
  }

  function notify(message: string) {
    setToast(message);
    window.setTimeout(() => setToast(""), 3200);
  }

  if (!authenticated) {
    return (
      <main className="login-shell">
        <form className="login-card" onSubmit={registerMode ? register : signIn}>
          <div className="brand-mark"><Gauge size={22} /></div>
          <p className="eyebrow">CONTROL PLANE</p>
          <h1>{registerMode ? "Create your account" : "Welcome back"}</h1>
          <p className="muted">{registerMode ? "Register to access the management workspace." : "Sign in with your management API credentials."}</p>
          <label>Email<input type="email" autoComplete="username" value={email} onChange={(event) => setEmail(event.target.value)} required /></label>
          <label>Password<input type="password" autoComplete={registerMode ? "new-password" : "current-password"} minLength={registerMode ? 12 : undefined} value={password} onChange={(event) => setPassword(event.target.value)} required /></label>
          {loginError && <p className="error">{loginError}</p>}
          <button className="primary full" type="submit">{registerMode ? "Create account" : "Sign in"} <KeyRound size={16} /></button>
          <button className="text-button centered" type="button" onClick={() => { setLoginError(""); setRegisterMode(!registerMode); }}>{registerMode ? "Already registered? Sign in" : "Create an account"}</button>
          <p className="fine-print">Credentials stay in memory for this browser session.</p>
        </form>
      </main>
    );
  }

  const current = location.pathname.startsWith("/policies")
    ? "policies"
    : location.pathname.startsWith("/applications")
      ? "applications"
      : "overview";

  return (
    <div className="layout">
      <aside className="sidebar">
        <Link className="brand" to="/"><span className="brand-mark"><Gauge size={20} /></span><span>Limit<span className="brand-light">line</span></span></Link>
        <div className="workspace-picker"><div className="workspace-icon">R</div><div><strong>Rate limiter</strong><small>Workspace</small></div><ChevronDown size={15} /></div>
        <p className="nav-caption">WORKSPACE</p>
        <nav>
          <Link className={current === "overview" ? "nav-link selected" : "nav-link"} to="/"><Gauge size={17} />Overview</Link>
          <Link className={current === "policies" ? "nav-link selected" : "nav-link"} to="/policies"><SlidersHorizontal size={17} />Policies<span className="nav-count">{policiesQuery.data?.length ?? "—"}</span></Link>
          <Link className={current === "applications" ? "nav-link selected" : "nav-link"} to="/applications"><Boxes size={17} />Applications</Link>
        </nav>
        <p className="nav-caption">SYSTEM</p>
        <div className="nav-link disabled"><Activity size={17} />Analytics</div>
        <div className="nav-link disabled"><Radio size={17} />Infrastructure</div>
        <div className="sidebar-bottom">
          <div className="help-card"><CircleHelp size={17} /><div><b>Need a hand?</b><small>Read the integration guide</small></div></div>
          <button className="user-button" onClick={signOut}><span className="avatar">{email.charAt(0).toUpperCase()}</span><span className="user-meta"><b>{email}</b><small>Operator</small></span><LogOut size={16} /></button>
        </div>
      </aside>

      <main className="main">
        <header className="topbar"><div className="breadcrumbs">Workspace <span>/</span> <b>{current[0].toUpperCase() + current.slice(1)}</b></div><div className="topbar-right"><span className="live-dot" />API connected<button className="icon-button" aria-label="Security"><Shield size={17} /></button></div></header>
        {policiesQuery.isError || applicationsQuery.isError ? <div className="banner error-banner">Unable to load management data. Check API connectivity and access permissions.</div> : null}
        <Routes>
          <Route path="/" element={<Overview
            applications={applicationsQuery.data ?? []}
            policies={policiesQuery.data ?? []}
            activePolicies={activePolicies}
            loading={policiesQuery.isLoading || applicationsQuery.isLoading}
            openPolicies={() => navigate("/policies")}
            openApplications={() => navigate("/applications")}
          />} />
          <Route path="/policies" element={<Policies
            policies={policiesQuery.data ?? []}
            loading={policiesQuery.isLoading}
            openForm={() => setShowPolicyForm(true)}
            onArchive={(id) => api.delete(`/policies/${id}`).then(() => queryClient.invalidateQueries({ queryKey: ["policies"] }).then(() => notify("Policy archived")))}
          />} />
          <Route path="/applications" element={<Applications
            applications={applicationsQuery.data ?? []}
            loading={applicationsQuery.isLoading}
            openForm={() => setShowAppForm(true)}
            openEnvironments={setSelectedApp}
            openCredentials={setSelectedCredentialApp}
          />} />
          <Route path="*" element={<Navigate to="/" replace />} />
        </Routes>
      </main>

      {showPolicyForm && <PolicyForm onClose={() => setShowPolicyForm(false)} onCreated={() => {
        setShowPolicyForm(false);
        queryClient.invalidateQueries({ queryKey: ["policies"] }).then(() => notify("Policy created"));
      }} />}
      {showAppForm && <ApplicationForm onClose={() => setShowAppForm(false)} onCreated={() => {
        setShowAppForm(false);
        queryClient.invalidateQueries({ queryKey: ["applications"] }).then(() => notify("Application created"));
      }} />}
      {selectedApp && <EnvironmentPanel application={selectedApp} policies={policiesQuery.data ?? []} onClose={() => setSelectedApp(null)} onChanged={() => {
        queryClient.invalidateQueries({ queryKey: ["applications"] });
      }} />}
      {selectedCredentialApp && <CredentialPanel application={selectedCredentialApp} onClose={() => setSelectedCredentialApp(null)} />}
      {toast && <div role="status" className="toast">{toast}</div>}
    </div>
  );
}

function Overview(props: {
  applications: ManagedApplication[];
  policies: Policy[];
  activePolicies: number;
  loading: boolean;
  openPolicies: () => void;
  openApplications: () => void;
}) {
  return <section className="content">
    <div className="page-heading"><div><p className="eyebrow">MONITORING</p><h1>Overview</h1><p className="muted">A live view of your managed rate-limiting configuration.</p></div><span className="updated-tag"><span className="live-dot" />Connected to management API</span></div>
    <div className="metric-grid">
      <Metric icon={<Boxes size={17} />} label="Applications" value={props.loading ? "…" : props.applications.length} detail="Registered services" />
      <Metric icon={<SlidersHorizontal size={17} />} label="Active policies" value={props.loading ? "…" : props.activePolicies} detail="Enabled configurations" />
      <Metric icon={<Shield size={17} />} label="Policy versions" value={props.loading ? "…" : props.policies.reduce((total, policy) => total + policy.version, 0)} detail="Version sum across policies" />
      <Metric icon={<Radio size={17} />} label="Runtime metrics" value="—" detail="Not yet integrated" muted />
    </div>
    <div className="grid-two">
      <div className="panel"><div className="panel-head"><div><h2>Policy inventory</h2><p>Configured rules from the management API</p></div><button className="text-button" onClick={props.openPolicies}>View policies →</button></div>
        {props.loading ? <Loading /> : props.policies.length ? <div className="table-wrap"><table><thead><tr><th>Policy</th><th>Algorithm</th><th>Limit</th><th>Status</th></tr></thead><tbody>{props.policies.slice(0, 5).map((policy) => <tr key={policy.id}><td><b>{policy.name}</b><small className="cell-sub">v{policy.version}</small></td><td><span className="algorithm">{formatAlgorithm(policy.algorithm)}</span></td><td>{policy.limit} <small>/ {policy.windowSeconds}s</small></td><td><Status value={policy.status} /></td></tr>)}</tbody></table></div> : <Empty icon={<SlidersHorizontal />} title="No policies yet" description="Create your first policy to define a request limit." action="Go to policies" onClick={props.openPolicies} />}
      </div>
      <div className="panel"><div className="panel-head"><div><h2>Applications</h2><p>Services registered to this workspace</p></div><button className="text-button" onClick={props.openApplications}>View all →</button></div>
        {props.loading ? <Loading /> : props.applications.length ? <div className="app-list">{props.applications.slice(0, 5).map((app) => <div className="app-row" key={app.id}><span className="app-icon">{app.name.slice(0, 1).toUpperCase()}</span><div className="app-label"><b>{app.name}</b><small>{app.ownerEmail}</small></div><Status value={app.status} /></div>)}</div> : <Empty icon={<Boxes />} title="No applications yet" description="Register a service to organize its environments and policies." action="View applications" onClick={props.openApplications} />}
      </div>
    </div>
    <div className="banner info-banner"><Shield size={18} /><div><b>Runtime analytics are not connected yet</b><span>Request totals and throughput will appear once runtime metric ingestion is implemented.</span></div></div>
  </section>;
}

function Metric({ icon, label, value, detail, muted = false }: { icon: React.ReactNode; label: string; value: React.ReactNode; detail: string; muted?: boolean }) {
  return <div className="metric-card"><div className="metric-top"><span className="metric-icon">{icon}</span><span>{label}</span></div><strong className={muted ? "metric-value dim" : "metric-value"}>{value}</strong><small>{detail}</small></div>;
}

function Policies({ policies, loading, openForm, onArchive }: { policies: Policy[]; loading: boolean; openForm: () => void; onArchive: (id: string) => void }) {
  const [filter, setFilter] = useState("");
  const filtered = policies.filter((policy) => policy.name.toLowerCase().includes(filter.toLowerCase()));
  return <section className="content">
    <div className="page-heading"><div><p className="eyebrow">CONFIGURATION</p><h1>Policies</h1><p className="muted">Define limits and assign rate-limiting behavior.</p></div><button className="primary" onClick={openForm}><Plus size={17} />New policy</button></div>
    <div className="panel"><div className="list-toolbar"><div><h2>All policies <span className="count-pill">{policies.length}</span></h2><p>Policy definitions currently stored by the backend</p></div><input className="search" placeholder="Filter policies…" value={filter} onChange={(event) => setFilter(event.target.value)} /></div>
      {loading ? <Loading /> : filtered.length ? <div className="table-wrap"><table><thead><tr><th>Name</th><th>Algorithm</th><th>Limit</th><th>Capacity</th><th>Version</th><th>Status</th><th /></tr></thead><tbody>{filtered.map((policy) => <tr key={policy.id}><td><b>{policy.name}</b></td><td><span className="algorithm">{formatAlgorithm(policy.algorithm)}</span></td><td>{policy.limit} / {policy.windowSeconds}s</td><td>{policy.capacity}</td><td>v{policy.version}</td><td><Status value={policy.status} /></td><td><button className="quiet-button" disabled={policy.status === "ARCHIVED"} onClick={() => onArchive(policy.id)}>Archive</button></td></tr>)}</tbody></table></div> : <Empty icon={<SlidersHorizontal />} title={filter ? "No matching policies" : "No policies yet"} description={filter ? "Try another search." : "Create a policy to get started."} action={filter ? undefined : "Create policy"} onClick={openForm} />}
    </div>
  </section>;
}

function Applications({ applications, loading, openForm, openEnvironments, openCredentials }: {
  applications: ManagedApplication[];
  loading: boolean;
  openForm: () => void;
  openEnvironments: (application: ManagedApplication) => void;
  openCredentials: (application: ManagedApplication) => void;
}) {
  return <section className="content">
    <div className="page-heading"><div><p className="eyebrow">INTEGRATIONS</p><h1>Applications</h1><p className="muted">Manage services and their runtime environments.</p></div><button className="primary" onClick={openForm}><Plus size={17} />Register application</button></div>
    <div className="panel"><div className="list-toolbar"><div><h2>Registered applications <span className="count-pill">{applications.length}</span></h2><p>Application records from the management API</p></div></div>
      {loading ? <Loading /> : applications.length ? <div className="table-wrap"><table><thead><tr><th>Application</th><th>Owner</th><th>Status</th><th>Created</th><th /></tr></thead><tbody>{applications.map((app) => <tr key={app.id}><td><div className="table-app"><span className="app-icon">{app.name.slice(0, 1).toUpperCase()}</span><b>{app.name}</b></div></td><td>{app.ownerEmail}</td><td><Status value={app.status} /></td><td>{new Date(app.createdAt).toLocaleDateString()}</td><td><button className="quiet-button" onClick={() => openEnvironments(app)}>Environments</button><button className="quiet-button" onClick={() => openCredentials(app)}>Credentials</button></td></tr>)}</tbody></table></div> : <Empty icon={<Boxes />} title="No applications registered" description="Register a service to organize its rate limits." action="Register application" onClick={openForm} />}
    </div>
  </section>;
}

function EnvironmentPanel({ application, policies, onClose, onChanged }: {
  application: ManagedApplication;
  policies: Policy[];
  onClose: () => void;
  onChanged: () => void;
}) {
  const [error, setError] = useState("");
  const queryClient = useQueryClient();
  const environments = useQuery({
    queryKey: ["environments", application.id],
    queryFn: async () => (await api.get<ManagedEnvironment[]>(`/applications/${application.id}/environments`)).data,
  });
  const assignments = useQuery({
    queryKey: ["assignments", application.id],
    queryFn: async () => (await api.get<PolicyAssignment[]>(`/applications/${application.id}/assignments`)).data,
  });
  const addEnvironment = useMutation({
    mutationFn: (name: string) => api.post(`/applications/${application.id}/environments`, { name }),
    onSuccess: () => {
      setError("");
      queryClient.invalidateQueries({ queryKey: ["environments", application.id] });
      onChanged();
    },
    onError: () => setError("Environment could not be added. Names must be unique within the application."),
  });
  const addAssignment = useMutation({
    mutationFn: (body: { policyId: string; environmentId?: string; endpointPattern: string; keyStrategy: string }) =>
      api.post(`/applications/${application.id}/assignments`, body),
    onSuccess: () => {
      setError("");
      queryClient.invalidateQueries({ queryKey: ["assignments", application.id] });
      onChanged();
    },
    onError: () => setError("Policy assignment could not be saved. Check the selected policy and endpoint pattern."),
  });
  const removeAssignment = useMutation({
    mutationFn: (assignmentId: string) =>
      api.delete(`/applications/${application.id}/assignments/${assignmentId}`),
    onSuccess: () => queryClient.invalidateQueries({ queryKey: ["assignments", application.id] }),
    onError: () => setError("Policy assignment could not be removed."),
  });
  const activePolicies = policies.filter((policy) => policy.status === "ACTIVE");
  return <div className="modal-backdrop" onMouseDown={(event) => { if (event.target === event.currentTarget) onClose(); }}><div className="modal">
    <div className="modal-head"><div><p className="eyebrow">APPLICATION ENVIRONMENTS</p><h2>{application.name}</h2></div><button className="icon-button" onClick={onClose} aria-label="Close"><X size={18} /></button></div>
    <form className="inline-form" onSubmit={(event) => {
      event.preventDefault();
      const data = new FormData(event.currentTarget);
      addEnvironment.mutate(String(data.get("name")));
      event.currentTarget.reset();
    }}><label>New environment<input name="name" placeholder="e.g. production" required maxLength={80} /></label><button className="primary" type="submit" disabled={addEnvironment.isPending}><Plus size={15} />Add</button></form>
    {error && <p className="error">{error}</p>}
    {environments.isLoading ? <Loading /> : environments.isError ? <p className="error">Unable to load environments.</p> : environments.data?.length ? <div className="app-list">{environments.data.map((environment) => <div className="app-row" key={environment.id}><span className="app-icon">{environment.name.slice(0, 1).toUpperCase()}</span><div className="app-label"><b>{environment.name}</b><small>{environment.id}</small></div><Status value={environment.status} /></div>)}</div> : <Empty icon={<Boxes />} title="No environments yet" description="Add development, staging, or production environments for this service." />}
    <div className="section-divider"><p className="eyebrow">POLICY ASSIGNMENTS</p><p className="muted">Attach a policy to an endpoint, optionally scoped to an environment.</p></div>
    {activePolicies.length ? <form className="assignment-form" onSubmit={(event) => {
      event.preventDefault();
      const data = new FormData(event.currentTarget);
      const environmentId = String(data.get("environmentId") ?? "");
      addAssignment.mutate({
        policyId: String(data.get("policyId")),
        ...(environmentId ? { environmentId } : {}),
        endpointPattern: String(data.get("endpointPattern")),
        keyStrategy: String(data.get("keyStrategy")),
      });
      event.currentTarget.reset();
    }}>
      <label>Policy<select name="policyId" required defaultValue=""><option value="" disabled>Select policy</option>{activePolicies.map((policy) => <option value={policy.id} key={policy.id}>{policy.name}</option>)}</select></label>
      <label>Environment<select name="environmentId" defaultValue=""><option value="">All environments</option>{environments.data?.map((environment) => <option value={environment.id} key={environment.id}>{environment.name}</option>)}</select></label>
      <label>Endpoint pattern<input name="endpointPattern" placeholder="/api/orders/**" required maxLength={255} /></label>
      <label>Key strategy<input name="keyStrategy" placeholder="API_KEY" required maxLength={80} /></label>
      <button className="primary" type="submit" disabled={addAssignment.isPending}><Plus size={15} />Assign policy</button>
    </form> : <p className="muted">Create an active policy before assigning one to this application.</p>}
    {assignments.isLoading ? <Loading /> : assignments.isError ? <p className="error">Unable to load policy assignments.</p> : assignments.data?.length ? <div className="app-list">{assignments.data.map((assignment) => {
      const policy = policies.find((candidate) => candidate.id === assignment.policyId);
      const environment = environments.data?.find((candidate) => candidate.id === assignment.environmentId);
      const environmentName = assignment.environmentId
        ? environment?.name ?? "Unknown environment"
        : "All environments";
      return <div className="app-row" key={assignment.id}><div className="app-label"><b>{policy?.name ?? "Unavailable policy"}</b><small>{assignment.endpointPattern} · {environmentName} · {assignment.keyStrategy}</small></div><button className="quiet-button" type="button" disabled={removeAssignment.isPending} onClick={() => removeAssignment.mutate(assignment.id)}>Remove</button></div>;
    })}</div> : <p className="muted">No policy assignments for this application yet.</p>}
    <div className="modal-actions"><button className="secondary" onClick={onClose}>Close</button></div>
  </div></div>;
}

function CredentialPanel({ application, onClose }: {
  application: ManagedApplication;
  onClose: () => void;
}) {
  const [error, setError] = useState("");
  const [created, setCreated] = useState<CreatedApiCredential | null>(null);
  const queryClient = useQueryClient();
  const credentials = useQuery({
    queryKey: ["credentials", application.id],
    queryFn: async () => (await api.get<ApiCredential[]>(`/applications/${application.id}/credentials`)).data,
  });
  const createCredential = useMutation({
    mutationFn: (name: string) => api.post<CreatedApiCredential>(`/applications/${application.id}/credentials`, { name }),
    onSuccess: ({ data }) => {
      setError("");
      setCreated(data);
      queryClient.invalidateQueries({ queryKey: ["credentials", application.id] });
    },
    onError: () => setError("Credential could not be created. Check the name and API availability."),
  });
  const revokeCredential = useMutation({
    mutationFn: (credentialId: string) =>
      api.post(`/applications/${application.id}/credentials/${credentialId}/revoke`),
    onSuccess: () => {
      setError("");
      queryClient.invalidateQueries({ queryKey: ["credentials", application.id] });
    },
    onError: () => setError("Credential could not be revoked."),
  });

  return <div className="modal-backdrop" onMouseDown={(event) => { if (event.target === event.currentTarget) onClose(); }}><div className="modal credential-modal">
    <div className="modal-head"><div><p className="eyebrow">APPLICATION CREDENTIALS</p><h2>{application.name}</h2></div><button className="icon-button" onClick={onClose} aria-label="Close"><X size={18} /></button></div>
    <p className="muted">Secrets are shown only once. Store a new secret securely before closing this window.</p>
    {created && <div className="secret-notice" role="status"><b>Copy this secret now</b><code>{created.secret}</code><small>It cannot be retrieved after you dismiss this message.</small><button className="secondary" type="button" onClick={() => setCreated(null)}>Dismiss secret</button></div>}
    <form className="inline-form" onSubmit={(event) => {
      event.preventDefault();
      const form = event.currentTarget;
      const data = new FormData(form);
      createCredential.mutate(String(data.get("name")));
      form.reset();
    }}>
      <label>Credential name<input name="name" placeholder="e.g. production service" required maxLength={120} /></label>
      <button className="primary" type="submit" disabled={createCredential.isPending}><Plus size={15} />Create</button>
    </form>
    {error && <p className="error">{error}</p>}
    {credentials.isLoading ? <Loading /> : credentials.isError ? <p className="error">Unable to load credentials.</p> : credentials.data?.length ? <div className="app-list">{credentials.data.map((credential) => <div className="app-row" key={credential.id}><div className="app-label"><b>{credential.name}</b><small>{credential.keyPrefix}… · created {new Date(credential.createdAt).toLocaleDateString()}</small></div><Status value={credential.revokedAt ? "REVOKED" : "ACTIVE"} />{!credential.revokedAt && <button className="quiet-button" type="button" disabled={revokeCredential.isPending} onClick={() => revokeCredential.mutate(credential.id)}>Revoke</button>}</div>)}</div> : <Empty icon={<KeyRound />} title="No credentials yet" description="Create an application credential to identify this service." />}
    <div className="modal-actions"><button className="secondary" onClick={onClose}>Close</button></div>
  </div></div>;
}

function PolicyForm({ onClose, onCreated }: { onClose: () => void; onCreated: () => void }) {
  const [algorithm, setAlgorithm] = useState<Policy["algorithm"]>("TOKEN_BUCKET");
  const [error, setError] = useState("");
  const mutation = useMutation({
    mutationFn: (body: object) => api.post("/policies", body),
    onSuccess: onCreated,
    onError: () => setError("Policy could not be saved. Check that the name is unique and the API is available."),
  });
  return <div className="modal-backdrop" onMouseDown={(event) => { if (event.target === event.currentTarget) onClose(); }}><form className="modal" onSubmit={(event) => {
    event.preventDefault();
    const data = new FormData(event.currentTarget);
    mutation.mutate({
      name: String(data.get("name")),
      algorithm,
      limit: Number(data.get("limit")),
      windowSeconds: Number(data.get("windowSeconds")),
      capacity: Number(data.get("capacity")),
      refillRate: Number(data.get("refillRate")),
      leakRate: Number(data.get("leakRate")),
    });
  }}>
    <div className="modal-head"><div><p className="eyebrow">NEW CONFIGURATION</p><h2>Create policy</h2></div><button className="icon-button" type="button" onClick={onClose} aria-label="Close"><X size={18} /></button></div>
    <label>Policy name<input name="name" placeholder="e.g. Public API default" required maxLength={120} /></label>
    <label>Algorithm<select value={algorithm} onChange={(event) => setAlgorithm(event.target.value as Policy["algorithm"])}><option value="TOKEN_BUCKET">Token bucket</option><option value="SLIDING_WINDOW">Weighted sliding window</option><option value="LEAKY_BUCKET">Leaky bucket</option></select></label>
    <div className="form-grid"><label>Maximum requests<input name="limit" type="number" min="1" defaultValue="100" required /></label><label>Window (seconds)<input name="windowSeconds" type="number" min="1" defaultValue="60" required /></label></div>
    <div className="form-grid"><label>Capacity<input name="capacity" type="number" min="1" defaultValue="100" required /></label><label>{algorithm === "LEAKY_BUCKET" ? "Leak rate / second" : "Refill rate / second"}<input name={algorithm === "LEAKY_BUCKET" ? "leakRate" : "refillRate"} type="number" min="0.000001" step="any" defaultValue="10" required /></label></div>
    <input type="hidden" name="refillRate" value="10" /><input type="hidden" name="leakRate" value="10" />
    {error && <p className="error">{error}</p>}
    <div className="modal-actions"><button type="button" className="secondary" onClick={onClose}>Cancel</button><button type="submit" className="primary" disabled={mutation.isPending}>{mutation.isPending ? "Saving…" : "Create policy"}</button></div>
  </form></div>;
}

function ApplicationForm({ onClose, onCreated }: { onClose: () => void; onCreated: () => void }) {
  const [error, setError] = useState("");
  const mutation = useMutation({
    mutationFn: (body: object) => api.post("/applications", body),
    onSuccess: onCreated,
    onError: () => setError("Application could not be saved. Check the name and try again."),
  });
  return <div className="modal-backdrop" onMouseDown={(event) => { if (event.target === event.currentTarget) onClose(); }}><form className="modal" onSubmit={(event) => {
    event.preventDefault();
    const data = new FormData(event.currentTarget);
    mutation.mutate({ name: String(data.get("name")), ownerEmail: String(data.get("ownerEmail")) });
  }}>
    <div className="modal-head"><div><p className="eyebrow">NEW INTEGRATION</p><h2>Register application</h2></div><button className="icon-button" type="button" onClick={onClose} aria-label="Close"><X size={18} /></button></div>
    <label>Application name<input name="name" placeholder="e.g. Checkout API" required maxLength={120} /></label>
    <label>Owner email<input name="ownerEmail" type="email" placeholder="team@example.com" required /></label>
    {error && <p className="error">{error}</p>}
    <div className="modal-actions"><button type="button" className="secondary" onClick={onClose}>Cancel</button><button type="submit" className="primary" disabled={mutation.isPending}>{mutation.isPending ? "Saving…" : "Register application"}</button></div>
  </form></div>;
}

function Empty({ icon, title, description, action, onClick }: { icon: React.ReactNode; title: string; description: string; action?: string; onClick?: () => void }) {
  return <div className="empty"><span className="empty-icon">{icon}</span><b>{title}</b><p>{description}</p>{action && <button className="secondary" onClick={onClick}>{action}</button>}</div>;
}

function Loading() {
  return <div className="loading"><span className="spinner" />Loading data…</div>;
}

function Status({ value }: { value: string }) {
  const positive = value === "ACTIVE";
  return <span className={positive ? "status active" : "status archived"}><span />{value.toLowerCase()}</span>;
}

function formatAlgorithm(value: string) {
  return value.toLowerCase().replaceAll("_", " ");
}

export default App;
