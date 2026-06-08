import { useState, useEffect } from "react";
import {
  uploadLogFile,
  generateEmbeddings,
  askQuestion,
  getUploadConfig,
} from "./api/logApi";
import { ToastContainer, toast } from "react-toastify";
import "react-toastify/dist/ReactToastify.css";

function App() {
  const [file, setFile] = useState(null);
  const [documentId, setDocumentId] = useState(null);
  const [loading, setLoading] = useState(false);

  const [question, setQuestion] = useState("");
  const [answer, setAnswer] = useState("");
  const [askLoading, setAskLoading] = useState(false);
  const [uploadConfig, setUploadConfig] = useState(null);

  useEffect(() => {
    getUploadConfig()
      .then((config) => setUploadConfig(config))
      .catch(() => {
        setUploadConfig({
          maxFileSizeMb: 100,
          allowedExtensions: [".log"],
        });
      });
  }, []);

  const getErrorMessage = (err) => {
    if (err.response?.data?.message) {
      return err.response.data.message;
    }

    if (err.code === "ERR_NETWORK") {
      return "File size should not be more than 100MB";
    }

    return "Something went wrong";
  };

  const validateFileBeforeUpload = () => {
    if (!file) {
      return "Please choose a .log file";
    }

    if (!uploadConfig) {
      return "";
    }

    const maxFileSizeMb = uploadConfig.maxFileSizeMb || 100;
    const maxFileSizeInBytes = maxFileSizeMb * 1024 * 1024;

    if (file.size > maxFileSizeInBytes) {
      return `File size should not be more than ${maxFileSizeMb}MB`;
    }

    const allowedExtensions = uploadConfig.allowedExtensions ||
      uploadConfig.allowedTypes || [".log"];

    const fileName = file.name.toLowerCase();

    const isAllowedFile = allowedExtensions.some((extension) =>
      fileName.endsWith(extension.toLowerCase()),
    );

    if (!isAllowedFile) {
      return "Upload only valid file format";
    }

    return "";
  };

  const handleUpload = async () => {
    const validationMessage = validateFileBeforeUpload();
    if (validationMessage) {
      toast.error(validationMessage);
      return;
    }

    const toastId = toast.loading("Uploading log file...");

    try {
      setLoading(true);
      setAnswer("");
      setQuestion("");
      setDocumentId(null);

      const uploadResponse = await uploadLogFile(file);

      toast.update(toastId, {
        render: "Analyzing log file...",
        type: "info",
        isLoading: true,
      });

      await generateEmbeddings(uploadResponse.documentId);

      setDocumentId(uploadResponse.documentId);

      toast.update(toastId, {
        render: "Log uploaded and analyzed successfully.",
        type: "success",
        isLoading: false,
        autoClose: 2000,
      });
    } catch (error) {
      toast.update(toastId, {
        render: getErrorMessage(error),
        type: "error",
        isLoading: false,
        autoClose: 2000,
      });
    } finally {
      setLoading(false);
    }
  };

  const handleAsk = async () => {
    if (!documentId) {
      toast.warning("Please upload a log file first.");
      return;
    }

    if (!question.trim()) {
      toast.warning("Please enter a question.");
      return;
    }

    try {
      setAskLoading(true);
      setAnswer("");

      const response = await askQuestion(documentId, question);
      setAnswer(response.answer);
    } catch (error) {
      toast.error("Failed to get AI response.");
    } finally {
      setAskLoading(false);
    }
  };

  return (
    <>
      <div className="app">
        <div className="header">
          <h1>LogAnalyzer AI</h1>
          <p>Upload a .log file and ask questions from its content.</p>
        </div>

        <div className="card">
          <h2>Upload Log File</h2>

          <label className="upload-box">
            <input
              type="file"
              accept=".log"
              onChange={(e) => setFile(e.target.files[0])}
              hidden
            />

            <div className="upload-icon">⬆</div>

            <p className="upload-text">Drop your log file here</p>

            {file && <div className="selected-file">📄 {file.name}</div>}
          </label>

          <div className="upload-meta">
            <span>ⓘ Supported files: .log</span>
            <span>Maximum size: 100 MB</span>
          </div>

          <button
            className="upload-btn"
            onClick={handleUpload}
            disabled={loading}
          >
            {loading ? "Processing..." : "Continue"}
          </button>
        </div>

        {documentId && (
          <div className="card">
            <h2>Ask Questions</h2>

            <textarea
              className="ask-textarea"
              placeholder="Example: Why is the application crashing frequently?"
              value={question}
              onChange={(e) => setQuestion(e.target.value)}
            />
            <button
              className="upload-btn"
              onClick={handleAsk}
              disabled={askLoading}
            >
              {askLoading ? "Analyzing..." : "Ask AI"}
            </button>

            {answer && (
              <div className="answer">
                <div>{answer}</div>
              </div>
            )}
          </div>
        )}
      </div>

      <ToastContainer position="top-right" autoClose={3000} theme="colored" />
    </>
  );
}

export default App;
