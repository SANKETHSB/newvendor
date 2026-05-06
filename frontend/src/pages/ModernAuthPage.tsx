import { useState, useEffect } from "react";
import { useNavigate, Link, useLocation } from "react-router-dom";
import { Container, Row, Col, Form, Button, Card } from "react-bootstrap";
import toast from "react-hot-toast";
import { useAuth } from "../context/AuthContext";
import { vendorService } from "../services/vendorService";
import type { VendorRegistrationRequest } from "../types";
import { validateForm, RULES, isValid } from "../utils/validation";
import { useTheme } from "../context/ThemeContext";
import { Moon, Sun, Building2, UserPlus, LogIn } from "lucide-react";
import "../styles/AuthPage.css";

export default function ModernAuthPage() {
  const [mode, setMode] = useState<"login" | "signup">("login");
  const [isLoading, setIsLoading] = useState(false);
  const [isAnimating, setIsAnimating] = useState(false);
  const navigate = useNavigate();
  const location = useLocation();
  const { login, loading } = useAuth();
  const { theme, toggle } = useTheme();

  useEffect(() => {
    if (localStorage.getItem("token")) {
      navigate("/dashboard");
    }
  }, [navigate]);

  // Handle mode toggle with animation
  const handleModeToggle = (newMode: "login" | "signup") => {
    if (newMode !== mode) {
      setIsAnimating(true);
      setTimeout(() => {
        setMode(newMode);
        setIsAnimating(false);
      }, 300);
    }
  };

  // Login states
  const [email, setEmail] = useState("");
  const [password, setPassword] = useState("");
  const [loginErrors, setLoginErrors] = useState<Record<string, string>>({});
  const [showPassword, setShowPassword] = useState(false);

  // Signup states - Full vendor registration
  const [signupForm, setSignupForm] = useState<VendorRegistrationRequest>({
    companyName: "",
    gstNumber: "",
    registrationId: "",
    contactEmail: "",
    contactPhone: "",
    address: "",
    name: "",
    password: "",
  });
  const [signupErrors, setSignupErrors] = useState<Record<string, string>>({});
  const [showSignupPassword, setShowSignupPassword] = useState(false);

  // Login submission
  const handleLoginSubmit = async (e: React.FormEvent) => {
    e.preventDefault();
    setLoginErrors({});

    const errors = validateForm({ email, password }, RULES.login);
    if (!isValid(errors)) {
      setLoginErrors(errors as Record<string, string>);
      toast.error("Please correct the highlighted fields.");
      return;
    }

    try {
      const data = await login({ email, password });
      toast.success(`Welcome back, ${data.name}`);
      const from =
        (location.state as { from?: { pathname: string } } | null)?.from
          ?.pathname ?? "/dashboard";
      navigate(from, { replace: true });
    } catch (err) {
      // Error handled by axios interceptor
    }
  };

  // Signup submission
  const handleSignupSubmit = async (e: React.FormEvent) => {
    e.preventDefault();
    setSignupErrors({});

    const errors = validateForm(signupForm, RULES.vendorRegistration);
    if (!isValid(errors)) {
      setSignupErrors(errors as Record<string, string>);
      toast.error("Please correct the highlighted fields.");
      return;
    }

    setIsLoading(true);
    try {
      await vendorService.register(signupForm);
      toast.success(
        "Registration submitted! Please check your email and verify to complete registration.",
        { duration: 8000 },
      );
      // Switch to login mode to show the user what's next
      handleModeToggle("login");
    } catch (err) {
      // Error handled by axios interceptor
    } finally {
      setIsLoading(false);
    }
  };

  const updateSignupField = <K extends keyof VendorRegistrationRequest>(
    key: K,
    value: VendorRegistrationRequest[K],
  ) => {
    setSignupForm((prev) => ({ ...prev, [key]: value }));
    setSignupErrors((prev) => {
      const { [key]: _, ...rest } = prev;
      return rest;
    });
  };

  return (
    <div
      className="auth-container"
      style={{
        padding: "20px",
      }}
    >
      {/* Theme Toggle */}
      <Button
        variant="link"
        onClick={toggle}
        className="position-absolute top-0 end-0 m-3 text-white theme-toggle"
        style={{ zIndex: 1000 }}
      >
        {theme === "dark" ? <Sun size={20} /> : <Moon size={20} />}
      </Button>

      <Container>
        <Row className="justify-content-center">
          <Col lg={11} xl={10}>
            <Card className="shadow-lg border-0 rounded-4 overflow-hidden auth-card">
              <Row className="g-0">
                {/* Left Panel - Black & White */}
                <Col
                  md={5}
                  className="text-white p-5 d-flex flex-column justify-content-center left-panel"
                >
                  <div style={{ position: "relative", zIndex: 1 }}>
                    {/* Logo */}
                    <div className="d-flex align-items-center mb-4 fade-in">
                      <div
                        className="rounded-3 d-flex align-items-center justify-content-center me-3 logo-icon"
                        style={{
                          width: "50px",
                          height: "50px",
                        }}
                      >
                        {mode === "signup" ? (
                          <Building2 size={28} />
                        ) : (
                          <span style={{ fontSize: "28px", fontWeight: "800" }}>
                            V
                          </span>
                        )}
                      </div>
                      <h2
                        className="mb-0 fw-bold"
                        style={{ fontSize: "1.8rem" }}
                      >
                        VendorMS
                      </h2>
                    </div>

                    {/* Mode Toggle Buttons */}
                    <div className="d-flex gap-2 mb-4">
                      <button
                        className={`mode-toggle-btn ${mode === "login" ? "active" : ""}`}
                        onClick={() => handleModeToggle("login")}
                        style={{ flex: 1 }}
                      >
                        <LogIn
                          size={18}
                          className="me-2"
                          style={{ display: "inline" }}
                        />
                        Login
                      </button>
                      <button
                        className={`mode-toggle-btn ${mode === "signup" ? "active" : ""}`}
                        onClick={() => handleModeToggle("signup")}
                        style={{ flex: 1 }}
                      >
                        <UserPlus
                          size={18}
                          className="me-2"
                          style={{ display: "inline" }}
                        />
                        Sign Up
                      </button>
                    </div>

                    {/* Heading */}
                    <h1
                      className="fw-bold mb-3 fade-in"
                      style={{
                        fontSize: "2rem",
                      }}
                    >
                      {mode === "signup"
                        ? "Join Our Vendor Network"
                        : "Welcome to VendorMS"}
                    </h1>

                    {/* Description */}
                    <p
                      className="mb-4 fade-in"
                      style={{
                        fontSize: "1.05rem",
                        opacity: 0.9,
                      }}
                    >
                      {mode === "signup" ? (
                        <>
                          Register your organization to
                          <br />
                          participate in RFQs and procurement.
                        </>
                      ) : (
                        <>
                          Sign in to your account to manage
                          <br />
                          RFQs, quotations, and purchase orders.
                        </>
                      )}
                    </p>

                    {/* Steps */}
                    <div className="d-flex flex-column gap-3">
                      {mode === "signup" ? (
                        <>
                          <div
                            className="d-flex align-items-center p-3 rounded-3 step-indicator"
                            style={{
                              background: "rgba(255, 255, 255, 0.1)",
                              border: "2px solid rgba(255, 255, 255, 0.3)",
                            }}
                          >
                            <div
                              className="rounded-circle d-flex align-items-center justify-content-center me-3 fw-bold"
                              style={{
                                width: "32px",
                                height: "32px",
                                background: "white",
                                color: "#667eea",
                              }}
                            >
                              1
                            </div>
                            <span>Enter company details</span>
                          </div>
                          <div
                            className="d-flex align-items-center p-3 rounded-3"
                            style={{
                              background: "rgba(255, 255, 255, 0.15)",
                              border: "2px solid rgba(255, 255, 255, 0.3)",
                              opacity: 0.6,
                            }}
                          >
                            <div
                              className="rounded-circle d-flex align-items-center justify-content-center me-3 fw-bold"
                              style={{
                                width: "32px",
                                height: "32px",
                                background: "rgba(255, 255, 255, 0.3)",
                              }}
                            >
                              2
                            </div>
                            <span>Verify your email</span>
                          </div>
                          <div
                            className="d-flex align-items-center p-3 rounded-3"
                            style={{
                              background: "rgba(255, 255, 255, 0.15)",
                              border: "2px solid rgba(255, 255, 255, 0.3)",
                              opacity: 0.6,
                            }}
                          >
                            <div
                              className="rounded-circle d-flex align-items-center justify-content-center me-3 fw-bold"
                              style={{
                                width: "32px",
                                height: "32px",
                                background: "rgba(255, 255, 255, 0.3)",
                              }}
                            >
                              3
                            </div>
                            <span>Wait for admin approval</span>
                          </div>
                        </>
                      ) : (
                        <>
                          <div
                            className="d-flex align-items-center p-3 rounded-3"
                            style={{
                              background: "rgba(255, 255, 255, 0.25)",
                              border: "2px solid rgba(255, 255, 255, 0.5)",
                            }}
                          >
                            <div
                              className="rounded-circle d-flex align-items-center justify-content-center me-3 fw-bold"
                              style={{
                                width: "32px",
                                height: "32px",
                                background: "white",
                                color: "#667eea",
                              }}
                            >
                              1
                            </div>
                            <span>Enter your credentials</span>
                          </div>
                          <div
                            className="d-flex align-items-center p-3 rounded-3"
                            style={{
                              background: "rgba(255, 255, 255, 0.15)",
                              border: "2px solid rgba(255, 255, 255, 0.3)",
                              opacity: 0.6,
                            }}
                          >
                            <div
                              className="rounded-circle d-flex align-items-center justify-content-center me-3 fw-bold"
                              style={{
                                width: "32px",
                                height: "32px",
                                background: "rgba(255, 255, 255, 0.3)",
                              }}
                            >
                              2
                            </div>
                            <span>Access your dashboard</span>
                          </div>
                        </>
                      )}
                    </div>
                  </div>
                </Col>

                {/* Right Panel - Form */}
                <Col md={7} className="p-5 right-panel">
                  <div
                    className={`form-content ${isAnimating ? "animating" : "fade-in"}`}
                    style={{ maxWidth: "550px", margin: "0 auto" }}
                  >
                    {mode === "signup" ? (
                      <>
                        <h2 className="fw-bold mb-2">Vendor Registration</h2>
                        <p className="text-muted mb-4 slide-in-right">
                          Register your organization to participate in RFQs.
                        </p>

                        <Form onSubmit={handleSignupSubmit}>
                          <Row>
                            <Col md={6}>
                              <Form.Group className="mb-3">
                                <Form.Label>Company Name *</Form.Label>
                                <Form.Control
                                  type="text"
                                  value={signupForm.companyName}
                                  onChange={(e) =>
                                    updateSignupField(
                                      "companyName",
                                      e.target.value,
                                    )
                                  }
                                  isInvalid={!!signupErrors.companyName}
                                  disabled={isLoading}
                                  required
                                />
                                <Form.Control.Feedback type="invalid">
                                  {signupErrors.companyName}
                                </Form.Control.Feedback>
                              </Form.Group>
                            </Col>
                            <Col md={6}>
                              <Form.Group className="mb-3">
                                <Form.Label>GST Number *</Form.Label>
                                <Form.Control
                                  type="text"
                                  placeholder="e.g. 27ABCDE1234F1Z5"
                                  value={signupForm.gstNumber}
                                  onChange={(e) =>
                                    updateSignupField(
                                      "gstNumber",
                                      e.target.value.toUpperCase(),
                                    )
                                  }
                                  isInvalid={!!signupErrors.gstNumber}
                                  disabled={isLoading}
                                  required
                                />
                                <Form.Control.Feedback type="invalid">
                                  {signupErrors.gstNumber}
                                </Form.Control.Feedback>
                              </Form.Group>
                            </Col>
                          </Row>

                          <Row>
                            <Col md={6}>
                              <Form.Group className="mb-3">
                                <Form.Label>Registration ID *</Form.Label>
                                <Form.Control
                                  type="text"
                                  value={signupForm.registrationId}
                                  onChange={(e) =>
                                    updateSignupField(
                                      "registrationId",
                                      e.target.value,
                                    )
                                  }
                                  isInvalid={!!signupErrors.registrationId}
                                  disabled={isLoading}
                                  required
                                />
                                <Form.Control.Feedback type="invalid">
                                  {signupErrors.registrationId}
                                </Form.Control.Feedback>
                              </Form.Group>
                            </Col>
                            <Col md={6}>
                              <Form.Group className="mb-3">
                                <Form.Label>Contact Email *</Form.Label>
                                <Form.Control
                                  type="email"
                                  value={signupForm.contactEmail}
                                  onChange={(e) =>
                                    updateSignupField(
                                      "contactEmail",
                                      e.target.value,
                                    )
                                  }
                                  isInvalid={!!signupErrors.contactEmail}
                                  disabled={isLoading}
                                  required
                                />
                                <Form.Control.Feedback type="invalid">
                                  {signupErrors.contactEmail}
                                </Form.Control.Feedback>
                              </Form.Group>
                            </Col>
                          </Row>

                          <Row>
                            <Col md={6}>
                              <Form.Group className="mb-3">
                                <Form.Label>Contact Phone</Form.Label>
                                <Form.Control
                                  type="text"
                                  value={signupForm.contactPhone}
                                  onChange={(e) =>
                                    updateSignupField(
                                      "contactPhone",
                                      e.target.value,
                                    )
                                  }
                                  isInvalid={!!signupErrors.contactPhone}
                                  disabled={isLoading}
                                />
                                <Form.Control.Feedback type="invalid">
                                  {signupErrors.contactPhone}
                                </Form.Control.Feedback>
                              </Form.Group>
                            </Col>
                            <Col md={6}>
                              <Form.Group className="mb-3">
                                <Form.Label>Your Full Name *</Form.Label>
                                <Form.Control
                                  type="text"
                                  value={signupForm.name}
                                  onChange={(e) =>
                                    updateSignupField("name", e.target.value)
                                  }
                                  isInvalid={!!signupErrors.name}
                                  disabled={isLoading}
                                  required
                                />
                                <Form.Control.Feedback type="invalid">
                                  {signupErrors.name}
                                </Form.Control.Feedback>
                              </Form.Group>
                            </Col>
                          </Row>

                          <Form.Group className="mb-3">
                            <Form.Label>Address</Form.Label>
                            <Form.Control
                              type="text"
                              value={signupForm.address}
                              onChange={(e) =>
                                updateSignupField("address", e.target.value)
                              }
                              isInvalid={!!signupErrors.address}
                              disabled={isLoading}
                            />
                            <Form.Control.Feedback type="invalid">
                              {signupErrors.address}
                            </Form.Control.Feedback>
                          </Form.Group>

                          <Form.Group className="mb-3">
                            <Form.Label>Password *</Form.Label>
                            <div className="position-relative">
                              <Form.Control
                                type={showSignupPassword ? "text" : "password"}
                                placeholder="Minimum 8 characters"
                                value={signupForm.password}
                                onChange={(e) =>
                                  updateSignupField("password", e.target.value)
                                }
                                isInvalid={!!signupErrors.password}
                                disabled={isLoading}
                                required
                                minLength={8}
                              />
                              <Button
                                variant="link"
                                className="position-absolute end-0 top-50 translate-middle-y text-muted"
                                style={{ textDecoration: "none", zIndex: 10 }}
                                onClick={() =>
                                  setShowSignupPassword(!showSignupPassword)
                                }
                                disabled={isLoading}
                              >
                                {showSignupPassword ? "👁️" : "👁️‍🗨️"}
                              </Button>
                              <Form.Control.Feedback type="invalid">
                                {signupErrors.password}
                              </Form.Control.Feedback>
                            </div>
                          </Form.Group>

                          <Button
                            variant="primary"
                            type="submit"
                            className="w-100 py-2 fw-semibold"
                            disabled={isLoading}
                            style={{
                              background:
                                "linear-gradient(135deg, #667eea 0%, #764ba2 100%)",
                              border: "none",
                            }}
                          >
                            {isLoading ? "Registering..." : "Register"}
                          </Button>
                        </Form>

                        <p className="text-center mt-4 text-muted">
                          Already have an account?{" "}
                          <a
                            href="#"
                            onClick={(e) => {
                              e.preventDefault();
                              setMode("login");
                            }}
                            style={{ color: "#667eea", fontWeight: "600" }}
                          >
                            Log in
                          </a>
                        </p>
                      </>
                    ) : (
                      <>
                        <h2 className="fw-bold mb-2">Log In</h2>
                        <p className="text-muted mb-4 fade-in">
                          Enter your credentials to access your dashboard.
                        </p>

                        <Form onSubmit={handleLoginSubmit}>
                          <Form.Group className="mb-3">
                            <Form.Label>Email</Form.Label>
                            <Form.Control
                              type="email"
                              placeholder="you@company.com"
                              value={email}
                              onChange={(e) => {
                                setEmail(e.target.value);
                                setLoginErrors((prev) => {
                                  const { email: _, ...rest } = prev;
                                  return rest;
                                });
                              }}
                              isInvalid={!!loginErrors.email}
                              disabled={loading}
                              required
                            />
                            <Form.Control.Feedback type="invalid">
                              {loginErrors.email}
                            </Form.Control.Feedback>
                          </Form.Group>

                          <Form.Group className="mb-3">
                            <Form.Label>Password</Form.Label>
                            <div className="position-relative">
                              <Form.Control
                                type={showPassword ? "text" : "password"}
                                placeholder="Enter your password"
                                value={password}
                                onChange={(e) => {
                                  setPassword(e.target.value);
                                  setLoginErrors((prev) => {
                                    const { password: _, ...rest } = prev;
                                    return rest;
                                  });
                                }}
                                isInvalid={!!loginErrors.password}
                                disabled={loading}
                                required
                              />
                              <Button
                                variant="link"
                                className="position-absolute end-0 top-50 translate-middle-y text-muted"
                                style={{ textDecoration: "none", zIndex: 10 }}
                                onClick={() => setShowPassword(!showPassword)}
                                disabled={loading}
                              >
                                {showPassword ? "👁️" : "👁️‍🗨️"}
                              </Button>
                              <Form.Control.Feedback type="invalid">
                                {loginErrors.password}
                              </Form.Control.Feedback>
                            </div>
                          </Form.Group>

                          <div className="text-center mb-3">
                            <Link
                              to="/reset-password"
                              style={{ color: "#667eea", fontSize: "0.9rem" }}
                            >
                              Forgot password?
                            </Link>
                          </div>

                          <Button
                            variant="primary"
                            type="submit"
                            className="w-100 py-2 fw-semibold"
                            disabled={loading || !email || !password}
                            style={{
                              background:
                                "linear-gradient(135deg, #667eea 0%, #764ba2 100%)",
                              border: "none",
                            }}
                          >
                            {loading ? "Logging in..." : "Log In"}
                          </Button>
                        </Form>

                        <p className="text-center mt-4 text-muted">
                          New vendor?{" "}
                          <a
                            href="#"
                            onClick={(e) => {
                              e.preventDefault();
                              setMode("signup");
                            }}
                            style={{ color: "#667eea", fontWeight: "600" }}
                          >
                            Register here
                          </a>
                        </p>

                        {/* Demo Credentials */}
                        <div
                          className="mt-4 p-3 rounded demo-credentials"
                          style={{
                            background: "#f8f9fa",
                            fontSize: "0.85rem",
                          }}
                        >
                          <div className="fw-semibold mb-2">
                            Demo credentials:
                          </div>
                          <div>
                            Admin: <code>admin@vms.com</code> /{" "}
                            <code>Admin@123</code>
                          </div>
                          <div>
                            Manager: <code>manager@vms.com</code> /{" "}
                            <code>Manager@123</code>
                          </div>
                          <div>
                            Compliance: <code>compliance@vms.com</code> /{" "}
                            <code>Compliance@123</code>
                          </div>
                        </div>
                      </>
                    )}
                  </div>
                </Col>
              </Row>
            </Card>
          </Col>
        </Row>
      </Container>
    </div>
  );
}
