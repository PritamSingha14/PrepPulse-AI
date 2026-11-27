import { API_BASE_URL } from './api-client';

export interface AudioTranscriptionResult {
  transcript: string;
  success: boolean;
  bytesReceived?: number;
  mimeType?: string;
  error?: string;
}

export interface AudioTranscriptionOptions {
  technicalContext?: string;
  candidateSkills?: string;
  questionContext?: string;
}

class AudioService {
  /**
   * Transcribe recorded audio blob into text using Gemini multimodal AI on the backend
   * with optional technical domain context biasing.
   */
  public async transcribeAudio(
    audioBlob: Blob,
    options?: AudioTranscriptionOptions
  ): Promise<AudioTranscriptionResult> {
    const formData = new FormData();
    const ext = audioBlob.type.includes('wav') ? 'wav' : 'webm';
    formData.append('file', audioBlob, `recording.${ext}`);

    if (options?.technicalContext) {
      formData.append('technicalContext', options.technicalContext);
    }
    if (options?.candidateSkills) {
      formData.append('candidateSkills', options.candidateSkills);
    }
    if (options?.questionContext) {
      formData.append('questionContext', options.questionContext);
    }

    try {
      const response = await fetch(`${API_BASE_URL}/api/audio/transcribe`, {
        method: 'POST',
        body: formData,
      });

      if (!response.ok) {
        throw new Error(`Server returned HTTP ${response.status}`);
      }

      const data: AudioTranscriptionResult = await response.json();
      return data;
    } catch (err: any) {
      console.error('Audio transcription request failed:', err);
      return {
        transcript: '',
        success: false,
        error: err.message || 'Audio transcription network error',
      };
    }
  }
}

export const audioService = new AudioService();
