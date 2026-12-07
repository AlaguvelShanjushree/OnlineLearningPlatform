
import React, { useCallback, useEffect, useState } from 'react';
import { useSearchParams } from 'react-router-dom';
import { Plus, Edit2, Trash2, HelpCircle } from 'lucide-react';
import { catalogApi, instructorApi, learnerApi } from '../../services/platformService';
import { useAuth } from '../../hooks/useAuth';
import { useToast } from '../../hooks/useToast';
import LoadingSpinner from '../../components/LoadingSpinner';
import ConfirmDialog from '../../components/ConfirmDialog';
import { extractApiError } from '../../utils/formatters';

const emptyQuestion = {
  questionText: '',
  optionA: '',
  optionB: '',
  optionC: '',
  optionD: '',
  correctOption: 'A',
  marks: 20
};

export default function InstructorLessonsPage() {
  const { user } = useAuth();
  const [searchParams] = useSearchParams();
  const { success, error } = useToast();

  const [courses, setCourses] = useState([]);
  const [selectedCourseId, setSelectedCourseId] = useState(
    searchParams.get('courseId') || ''
  );
  const [lessons, setLessons] = useState([]);
  const [quizzes, setQuizzes] = useState([]);
  const [loading, setLoading] = useState(true);

  const [lessonModal, setLessonModal] = useState(false);
  const [editingLesson, setEditingLesson] = useState(null);
  const [lessonForm, setLessonForm] = useState({
    title: '',
    description: '',
    lessonOrder: 1,
    durationMinutes: 25
  });
  const [deleteTarget, setDeleteTarget] = useState(null);

  const [quizModal, setQuizModal] = useState(false);
  const [quizForm, setQuizForm] = useState({
    title: '',
    totalMarks: 100,
    passingMarks: 40,
    maxAttempts: 3,
    status: 'ACTIVE'
  });

  const [questionModal, setQuestionModal] = useState(false);
  const [selectedQuiz, setSelectedQuiz] = useState(null);
  const [questionForm, setQuestionForm] = useState(emptyQuestion);
  const [savingQuestion, setSavingQuestion] = useState(false);

  const [questions, setQuestions] = useState([]);
  const [loadingQuestions, setLoadingQuestions] = useState(false);
  const [editingQuestion, setEditingQuestion] = useState(null);
  const [questionDeleteTarget, setQuestionDeleteTarget] = useState(null);

  useEffect(() => {
    if (!user?.instructorId) {
      setLoading(false);
      return;
    }

    catalogApi.listCourses({
      instructorId: user.instructorId,
      size: 50
    })
      .then((res) => {
        const list = res.content || [];
        setCourses(list);

        if (!selectedCourseId && list.length > 0) {
          setSelectedCourseId(String(list[0].id));
        }
      })
      .catch((err) => error(extractApiError(err)))
      .finally(() => setLoading(false));
  }, [user, selectedCourseId, error]);

  const loadCourseItems = useCallback(() => {
    if (!selectedCourseId) {
      setLessons([]);
      setQuizzes([]);
      setQuestions([]);
      setSelectedQuiz(null);
      return;
    }

    Promise.all([
      catalogApi.listLessons(selectedCourseId),
      learnerApi.listCourseQuizzes(selectedCourseId)
    ])
      .then(([ls, qs]) => {
        setLessons(ls || []);
        setQuizzes(qs || []);
      })
      .catch((err) =>
        error(extractApiError(err, 'Failed to load course items'))
      );
  }, [selectedCourseId, error]);

  useEffect(() => {
    loadCourseItems();
  }, [loadCourseItems]);

  useEffect(() => {
    setSelectedQuiz(null);
    setQuestions([]);
  }, [selectedCourseId]);

  const openAddLesson = () => {
    setEditingLesson(null);
    setLessonForm({
      title: '',
      description: '',
      lessonOrder: lessons.length + 1,
      durationMinutes: 25
    });
    setLessonModal(true);
  };

  const openEditLesson = (l) => {
    setEditingLesson(l);
    setLessonForm({
      title: l.title,
      description: l.description || '',
      lessonOrder: l.lessonOrder,
      durationMinutes: l.durationMinutes
    });
    setLessonModal(true);
  };

  const handleSaveLesson = async (e) => {
    e.preventDefault();

    try {
      const payload = {
        courseId: Number(selectedCourseId),
        title: lessonForm.title,
        description: lessonForm.description,
        lessonOrder: Number(lessonForm.lessonOrder),
        durationMinutes: Number(lessonForm.durationMinutes)
      };

      if (editingLesson) {
        await catalogApi.updateLesson(editingLesson.id, payload);
        success('Lesson updated.');
      } else {
        await catalogApi.createLesson(payload);
        success('Lesson added.');
      }

      setLessonModal(false);
      loadCourseItems();
    } catch (err) {
      error(extractApiError(err, 'Failed to save lesson'));
    }
  };

  const handleDeleteLesson = async () => {
    if (!deleteTarget) return;

    try {
      await catalogApi.deleteLesson(deleteTarget.id);
      success('Lesson deleted.');
      setDeleteTarget(null);
      loadCourseItems();
    } catch (err) {
      error(
        extractApiError(
          err,
          'Cannot delete lesson (progress records may exist)'
        )
      );
      setDeleteTarget(null);
    }
  };

  const handleCreateQuiz = async (e) => {
    e.preventDefault();

    try {
      await instructorApi.createQuiz({
        courseId: Number(selectedCourseId),
        title: quizForm.title,
        totalMarks: Number(quizForm.totalMarks),
        passingMarks: Number(quizForm.passingMarks),
        maxAttempts: Number(quizForm.maxAttempts),
        status: quizForm.status
      });

      success('Quiz created. You can now add questions.');
      setQuizModal(false);
      setQuizForm({
        title: '',
        totalMarks: 100,
        passingMarks: 40,
        maxAttempts: 3,
        status: 'ACTIVE'
      });
      loadCourseItems();
    } catch (err) {
      error(extractApiError(err, 'Failed to create quiz'));
    }
  };

  const openQuestionModal = (quiz) => {
    setSelectedQuiz(quiz);
    setEditingQuestion(null);
    setQuestionForm(emptyQuestion);
    setQuestionModal(true);
  };

  const handleViewQuestions = async (quiz) => {
    setSelectedQuiz(quiz);
    setLoadingQuestions(true);
    setQuestions([]);

    try {
      const result = await learnerApi.listQuizQuestions(quiz.id);
      setQuestions(result || []);
    } catch (err) {
      error(extractApiError(err, 'Failed to load questions'));
    } finally {
      setLoadingQuestions(false);
    }
  };

  const openEditQuestion = (question) => {
    setEditingQuestion(question);
    setQuestionForm({
      questionText: question.questionText || '',
      optionA: question.optionA || '',
      optionB: question.optionB || '',
      optionC: question.optionC || '',
      optionD: question.optionD || '',
      correctOption: question.correctOption || 'A',
      marks: question.marks ?? 20
    });
    setQuestionModal(true);
  };

  const handleSaveQuestion = async (e) => {
    e.preventDefault();

    if (!selectedQuiz) return;

    setSavingQuestion(true);

    const payload = {
      questionText: questionForm.questionText.trim(),
      optionA: questionForm.optionA.trim(),
      optionB: questionForm.optionB.trim(),
      optionC: questionForm.optionC.trim() || null,
      optionD: questionForm.optionD.trim() || null,
      correctOption: questionForm.correctOption,
      marks: Number(questionForm.marks)
    };

    try {
      if (editingQuestion) {
        await instructorApi.updateQuizQuestion(
          selectedQuiz.id,
          editingQuestion.id,
          payload
        );
        success('Question updated successfully.');
      } else {
        await instructorApi.addQuizQuestion(selectedQuiz.id, payload);
        success('Question added successfully.');
      }

      setQuestionModal(false);
      setEditingQuestion(null);
      setQuestionForm(emptyQuestion);

      await handleViewQuestions(selectedQuiz);
    } catch (err) {
      error(extractApiError(err, 'Failed to save question'));
    } finally {
      setSavingQuestion(false);
    }
  };

  const handleDeleteQuestion = async () => {
    if (!questionDeleteTarget || !selectedQuiz) return;

    try {
      await instructorApi.deleteQuizQuestion(
        selectedQuiz.id,
        questionDeleteTarget.id
      );

      success('Question deleted successfully.');
      setQuestionDeleteTarget(null);

      await handleViewQuestions(selectedQuiz);
    } catch (err) {
      error(extractApiError(err, 'Failed to delete question'));
      setQuestionDeleteTarget(null);
    }
  };

  if (loading) return <LoadingSpinner />;

  return (
    <div>
      <div className="page-header">
        <div>
          <h1 className="page-title">Lesson &amp; Quiz Management</h1>
          <p className="page-subtitle">
            Manage ordered lessons and quizzes for your courses.
          </p>
        </div>

        {selectedCourseId && (
          <div style={{ display: 'flex', gap: 10 }}>
            <button
              type="button"
              className="btn btn-outline"
              onClick={() => setQuizModal(true)}
            >
              <HelpCircle size={16} /> Add Quiz
            </button>

            <button
              type="button"
              className="btn btn-primary"
              onClick={openAddLesson}
            >
              <Plus size={16} /> Add Lesson
            </button>
          </div>
        )}
      </div>

      <div className="card filter-bar">
        <label className="form-label" style={{ margin: 0 }}>
          Select Course:
        </label>

        <select
          className="form-control"
          style={{ maxWidth: 400 }}
          value={selectedCourseId}
          onChange={(e) => setSelectedCourseId(e.target.value)}
        >
          {courses.map((c) => (
            <option key={c.id} value={c.id}>
              {c.title}
            </option>
          ))}
        </select>
      </div>

      <div className="grid-2">
        <div className="card">
          <h3 style={{ marginTop: 0, color: 'var(--navy)' }}>
            Lessons ({lessons.length})
          </h3>

          {lessons.length === 0 ? (
            <p style={{ color: 'var(--muted)' }}>No lessons yet.</p>
          ) : (
            <div className="table-wrap">
              <table className="table">
                <thead>
                  <tr>
                    <th>Order</th>
                    <th>Title</th>
                    <th>Mins</th>
                    <th>Actions</th>
                  </tr>
                </thead>

                <tbody>
                  {lessons.map((l) => (
                    <tr key={l.id}>
                      <td>#{l.lessonOrder}</td>
                      <td>
                        <div style={{ fontWeight: 600 }}>{l.title}</div>
                        <div
                          style={{
                            fontSize: '0.8rem',
                            color: 'var(--muted)'
                          }}
                        >
                          {l.description}
                        </div>
                      </td>
                      <td>{l.durationMinutes}</td>
                      <td>
                        <div style={{ display: 'flex', gap: 6 }}>
                          <button
                            type="button"
                            className="btn btn-outline btn-sm"
                            onClick={() => openEditLesson(l)}
                          >
                            <Edit2 size={13} />
                          </button>

                          <button
                            type="button"
                            className="btn btn-danger btn-sm"
                            onClick={() => setDeleteTarget(l)}
                          >
                            <Trash2 size={13} />
                          </button>
                        </div>
                      </td>
                    </tr>
                  ))}
                </tbody>
              </table>
            </div>
          )}
        </div>

        <div className="card">
          <h3 style={{ marginTop: 0, color: 'var(--navy)' }}>
            Course Quizzes ({quizzes.length})
          </h3>

          {quizzes.length === 0 ? (
            <p style={{ color: 'var(--muted)' }}>No quizzes yet.</p>
          ) : (
            <div
              style={{
                display: 'flex',
                flexDirection: 'column',
                gap: 10
              }}
            >
              {quizzes.map((q) => (
                <div
                  key={q.id}
                  style={{
                    padding: 14,
                    border: '1px solid var(--border)',
                    borderRadius: 10
                  }}
                >
                  <div style={{ fontWeight: 700, color: 'var(--navy)' }}>
                    {q.title}
                  </div>

                  <div
                    style={{
                      fontSize: '0.85rem',
                      color: 'var(--muted)',
                      marginTop: 4
                    }}
                  >
                    Passing: {q.passingMarks} / {q.totalMarks}
                    {' • '}Max Attempts: {q.maxAttempts}
                    {' • '}Status: {q.status}
                  </div>

                  <div
                    style={{
                      display: 'flex',
                      gap: 8,
                      marginTop: 10,
                      flexWrap: 'wrap'
                    }}
                  >
                    <button
                      type="button"
                      className="btn btn-outline btn-sm"
                      onClick={() => handleViewQuestions(q)}
                    >
                      View Questions
                    </button>

                    <button
                      type="button"
                      className="btn btn-primary btn-sm"
                      onClick={() => openQuestionModal(q)}
                    >
                      <Plus size={14} /> Add Question
                    </button>
                  </div>

                  {selectedQuiz?.id === q.id && (
                    <div style={{ marginTop: 14 }}>
                      <h4 style={{ color: 'var(--navy)' }}>
                        Questions ({questions.length})
                      </h4>

                      {loadingQuestions ? (
                        <p>Loading questions...</p>
                      ) : questions.length === 0 ? (
                        <p style={{ color: 'var(--muted)' }}>
                          No questions added yet.
                        </p>
                      ) : (
                        questions.map((question, index) => (
                          <div
                            key={question.id}
                            style={{
                              border: '1px solid var(--border)',
                              borderRadius: 8,
                              padding: 12,
                              marginBottom: 10
                            }}
                          >
                            <strong>
                              Q{index + 1}. {question.questionText}
                            </strong>

                            <div
                              style={{
                                marginTop: 8,
                                fontSize: '0.9rem'
                              }}
                            >
                              <div>A. {question.optionA}</div>
                              <div>B. {question.optionB}</div>
                              {question.optionC && (
                                <div>C. {question.optionC}</div>
                              )}
                              {question.optionD && (
                                <div>D. {question.optionD}</div>
                              )}
                            </div>

                            <div
                              style={{
                                marginTop: 8,
                                color: 'var(--muted)'
                              }}
                            >
                              Correct Answer: {question.correctOption || 'Not available'}
                              {' • '}Marks: {question.marks}
                            </div>

                            <div
                              style={{
                                display: 'flex',
                                gap: 8,
                                marginTop: 10
                              }}
                            >
                              <button
                                type="button"
                                className="btn btn-outline btn-sm"
                                onClick={() => openEditQuestion(question)}
                              >
                                <Edit2 size={13} /> Edit
                              </button>

                              <button
                                type="button"
                                className="btn btn-danger btn-sm"
                                onClick={() =>
                                  setQuestionDeleteTarget(question)
                                }
                              >
                                <Trash2 size={13} /> Delete
                              </button>
                            </div>
                          </div>
                        ))
                      )}
                    </div>
                  )}
                </div>
              ))}
            </div>
          )}
        </div>
      </div>

      {lessonModal && (
        <div
          className="modal-backdrop"
          onClick={() => setLessonModal(false)}
        >
          <div
            className="modal-card"
            onClick={(e) => e.stopPropagation()}
          >
            <h3 style={{ marginTop: 0 }}>
              {editingLesson ? 'Edit Lesson' : 'Add Lesson'}
            </h3>

            <form onSubmit={handleSaveLesson}>
              <div className="form-group">
                <label className="form-label">Lesson Title</label>
                <input
                  className="form-control"
                  value={lessonForm.title}
                  onChange={(e) =>
                    setLessonForm({
                      ...lessonForm,
                      title: e.target.value
                    })
                  }
                  required
                />
              </div>

              <div className="form-group">
                <label className="form-label">
                  Lesson Content / Description
                </label>
                <textarea
                  className="form-control"
                  rows={4}
                  value={lessonForm.description}
                  onChange={(e) =>
                    setLessonForm({
                      ...lessonForm,
                      description: e.target.value
                    })
                  }
                />
              </div>

              <div className="grid-2">
                <div className="form-group">
                  <label className="form-label">Lesson Order</label>
                  <input
                    type="number"
                    min="1"
                    className="form-control"
                    value={lessonForm.lessonOrder}
                    onChange={(e) =>
                      setLessonForm({
                        ...lessonForm,
                        lessonOrder: e.target.value
                      })
                    }
                    required
                  />
                </div>

                <div className="form-group">
                  <label className="form-label">
                    Duration (Minutes)
                  </label>
                  <input
                    type="number"
                    min="1"
                    className="form-control"
                    value={lessonForm.durationMinutes}
                    onChange={(e) =>
                      setLessonForm({
                        ...lessonForm,
                        durationMinutes: e.target.value
                      })
                    }
                    required
                  />
                </div>
              </div>

              <div
                style={{
                  display: 'flex',
                  justifyContent: 'flex-end',
                  gap: 10
                }}
              >
                <button
                  type="button"
                  className="btn btn-outline"
                  onClick={() => setLessonModal(false)}
                >
                  Cancel
                </button>

                <button type="submit" className="btn btn-primary">
                  Save Lesson
                </button>
              </div>
            </form>
          </div>
        </div>
      )}

      {quizModal && (
        <div
          className="modal-backdrop"
          onClick={() => setQuizModal(false)}
        >
          <div
            className="modal-card"
            onClick={(e) => e.stopPropagation()}
          >
            <h3 style={{ marginTop: 0 }}>Create Quiz</h3>

            <form onSubmit={handleCreateQuiz}>
              <div className="form-group">
                <label className="form-label">Quiz Title</label>
                <input
                  className="form-control"
                  value={quizForm.title}
                  onChange={(e) =>
                    setQuizForm({
                      ...quizForm,
                      title: e.target.value
                    })
                  }
                  required
                />
              </div>

              <div className="grid-3">
                <div className="form-group">
                  <label className="form-label">Total Marks</label>
                  <input
                    type="number"
                    min="1"
                    max="100"
                    className="form-control"
                    value={quizForm.totalMarks}
                    onChange={(e) =>
                      setQuizForm({
                        ...quizForm,
                        totalMarks: e.target.value
                      })
                    }
                    required
                  />
                </div>

                <div className="form-group">
                  <label className="form-label">Passing Marks</label>
                  <input
                    type="number"
                    min="0"
                    max="100"
                    className="form-control"
                    value={quizForm.passingMarks}
                    onChange={(e) =>
                      setQuizForm({
                        ...quizForm,
                        passingMarks: e.target.value
                      })
                    }
                    required
                  />
                </div>

                <div className="form-group">
                  <label className="form-label">Max Attempts</label>
                  <input
                    type="number"
                    min="1"
                    className="form-control"
                    value={quizForm.maxAttempts}
                    onChange={(e) =>
                      setQuizForm({
                        ...quizForm,
                        maxAttempts: e.target.value
                      })
                    }
                    required
                  />
                </div>
              </div>

              <div
                style={{
                  display: 'flex',
                  justifyContent: 'flex-end',
                  gap: 10
                }}
              >
                <button
                  type="button"
                  className="btn btn-outline"
                  onClick={() => setQuizModal(false)}
                >
                  Cancel
                </button>

                <button type="submit" className="btn btn-primary">
                  Create Quiz
                </button>
              </div>
            </form>
          </div>
        </div>
      )}

      {questionModal && selectedQuiz && (
        <div
          className="modal-backdrop"
          onClick={() => {
            if (!savingQuestion) {
              setQuestionModal(false);
              setEditingQuestion(null);
            }
          }}
        >
          <div
            className="modal-card"
            onClick={(e) => e.stopPropagation()}
          >
            <h3 style={{ marginTop: 0 }}>
              {editingQuestion ? 'Edit Question' : 'Add Question'}
            </h3>

            <p style={{ color: 'var(--muted)' }}>
              {selectedQuiz.title}
            </p>

            <form onSubmit={handleSaveQuestion}>
              <div className="form-group">
                <label className="form-label">Question</label>
                <textarea
                  className="form-control"
                  rows={3}
                  maxLength={1000}
                  value={questionForm.questionText}
                  onChange={(e) =>
                    setQuestionForm({
                      ...questionForm,
                      questionText: e.target.value
                    })
                  }
                  required
                />
              </div>

              {['A', 'B', 'C', 'D'].map((option) => (
                <div className="form-group" key={option}>
                  <label className="form-label">
                    Option {option}
                    {option === 'A' || option === 'B' ? ' *' : ' (Optional)'}
                  </label>

                  <input
                    className="form-control"
                    maxLength={500}
                    value={questionForm[`option${option}`]}
                    onChange={(e) =>
                      setQuestionForm({
                        ...questionForm,
                        [`option${option}`]: e.target.value
                      })
                    }
                    required={option === 'A' || option === 'B'}
                  />
                </div>
              ))}

              <div className="grid-2">
                <div className="form-group">
                  <label className="form-label">Correct Answer</label>
                  <select
                    className="form-control"
                    value={questionForm.correctOption}
                    onChange={(e) =>
                      setQuestionForm({
                        ...questionForm,
                        correctOption: e.target.value
                      })
                    }
                  >
                    <option value="A">Option A</option>
                    <option value="B">Option B</option>
                    <option value="C" disabled={!questionForm.optionC.trim()}>
                      Option C
                    </option>
                    <option value="D" disabled={!questionForm.optionD.trim()}>
                      Option D
                    </option>
                  </select>
                </div>

                <div className="form-group">
                  <label className="form-label">Marks</label>
                  <input
                    type="number"
                    min="0.5"
                    step="0.5"
                    className="form-control"
                    value={questionForm.marks}
                    onChange={(e) =>
                      setQuestionForm({
                        ...questionForm,
                        marks: e.target.value
                      })
                    }
                    required
                  />
                </div>
              </div>

              <div
                style={{
                  display: 'flex',
                  justifyContent: 'flex-end',
                  gap: 10
                }}
              >
                <button
                  type="button"
                  className="btn btn-outline"
                  onClick={() => {
                    setQuestionModal(false);
                    setEditingQuestion(null);
                  }}
                  disabled={savingQuestion}
                >
                  Cancel
                </button>

                <button
                  type="submit"
                  className="btn btn-primary"
                  disabled={savingQuestion}
                >
                  {savingQuestion
                    ? 'Saving...'
                    : editingQuestion
                      ? 'Update Question'
                      : 'Save Question'}
                </button>
              </div>
            </form>
          </div>
        </div>
      )}

      <ConfirmDialog
        open={Boolean(deleteTarget)}
        title="Delete Lesson"
        message={`Delete lesson "${deleteTarget?.title}"?`}
        confirmText="Delete"
        onConfirm={handleDeleteLesson}
        onCancel={() => setDeleteTarget(null)}
      />

      <ConfirmDialog
        open={Boolean(questionDeleteTarget)}
        title="Delete Quiz Question"
        message={`Delete question "${questionDeleteTarget?.questionText}"?`}
        confirmText="Delete"
        onConfirm={handleDeleteQuestion}
        onCancel={() => setQuestionDeleteTarget(null)}
      />
    </div>
  );
}
