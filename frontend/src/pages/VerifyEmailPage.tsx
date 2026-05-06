import { useEffect, useState } from "react";
import { Link, useSearchParams, useNavigate } from "react-router-dom";
import { Container, Card, Button, Spinner } from "react-bootstrap";
import { CheckCircle, XCircle, Clock } from "lucide-react";
import api from "../services/axiosInstance";

type Status = "verifying" | "success" | "error";

export default function VerifyEmailPage() {
  const [params] = useSearchParams();
  const navigate = useNavigate();
  const token = params.get("token");
  const [status, setStatus] = useState<Status>("verifying");
  const [message, setMessage] = useState("Verifying your email…");

  useEffect(() => {
    if (!token) {
      setStatus("error");
      setMessage("Missing verification token in the link.");
      return;
    }
    (async () => {
      try {
        const resp = await api.get(`/auth/verify-email`, { params: { token } });
        setStatus("success");
        setMessage(resp.data?.message ?? "Email verified successfully.");
      } catch (e: any) {
        setStatus("error");
        setMessage(
          e?.response?.data?.message ??
            "Verification failed. The link may be invalid or expired.",
        );
      }
    })();
  }, [token]);

  return (
    <div
      className="d-flex align-items-center justify-content-center"
      style={{
        minHeight: "100vh",
        background: "linear-gradient(135deg, #667eea 0%, #764ba2 100%)",
      }}
    >
      <Container>
        <div className="row justify-content-center">
          <div className="col-md-6 col-lg-5">
            <Card className="shadow-lg border-0 rounded-4">
              <Card.Body className="p-5 text-center">
                {/* Icon */}
                <div className="mb-4">
                  {status === "verifying" && (
                    <Spinner
                      animation="border"
                      variant="primary"
                      style={{ width: "60px", height: "60px" }}
                    />
                  )}
                  {status === "success" && (
                    <CheckCircle
                      size={60}
                      className="text-success"
                      strokeWidth={2}
                    />
                  )}
                  {status === "error" && (
                    <XCircle
                      size={60}
                      className="text-danger"
                      strokeWidth={2}
                    />
                  )}
                </div>

                {/* Title */}
                <h2 className="fw-bold mb-3">
                  {status === "verifying" && "Verifying Email"}
                  {status === "success" && "Email Verified!"}
                  {status === "error" && "Verification Failed"}
                </h2>

                {/* Message */}
                <p
                  className={`mb-4 ${
                    status === "success"
                      ? "text-success"
                      : status === "error"
                        ? "text-danger"
                        : "text-muted"
                  }`}
                  style={{ fontSize: "1.05rem" }}
                >
                  {message}
                </p>

                {/* Success additional info */}
                {status === "success" && (
                  <div
                    className="alert alert-info d-flex align-items-start text-start mb-4"
                    style={{ background: "#e3f2fd", border: "none" }}
                  >
                    <Clock
                      size={24}
                      className="me-3 mt-1 flex-shrink-0"
                      style={{ color: "#1976d2" }}
                    />
                    <div>
                      <strong className="d-block mb-1">
                        Pending Admin Approval
                      </strong>
                      <small>
                        Your registration is now complete and pending admin
                        approval. You will receive an email notification once an
                        admin approves your account. After approval, you can log
                        in and access the system.
                      </small>
                    </div>
                  </div>
                )}

                {/* Action Button */}
                <Button
                  variant="primary"
                  size="lg"
                  className="w-100"
                  onClick={() => navigate("/login")}
                  style={{
                    background:
                      "linear-gradient(135deg, #667eea 0%, #764ba2 100%)",
                    border: "none",
                    padding: "12px",
                  }}
                >
                  Back to Login
                </Button>

                {/* Error additional help */}
                {status === "error" && (
                  <div className="mt-4">
                    <p className="text-muted small mb-2">
                      Need help? Try registering again or contact support.
                    </p>
                    <Link
                      to="/register"
                      className="text-decoration-none"
                      style={{ color: "#667eea", fontWeight: "600" }}
                    >
                      Register Again
                    </Link>
                  </div>
                )}
              </Card.Body>
            </Card>
          </div>
        </div>
      </Container>
    </div>
  );
}
