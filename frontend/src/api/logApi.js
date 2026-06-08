import axios from "axios";

const BASE_URL = "http://localhost:8080/api/logs";

export const uploadLogFile = async (file) => {
  const formData = new FormData();
  formData.append("file", file);

  const response = await axios.post(`${BASE_URL}/upload`, formData);
  return response.data;
};

export const generateEmbeddings = async (documentId) => {
  const response = await axios.post(`${BASE_URL}/${documentId}/embeddings`);
  return response.data;
};

export const askQuestion = async (documentId, question) => {
  const response = await axios.post(`${BASE_URL}/${documentId}/ask`, {
    question,
  });

  return response.data;
};

export const getUploadConfig = async () => {
  const response = await apiClient.get("/api/documents/upload-config");
  return response.data;
};
